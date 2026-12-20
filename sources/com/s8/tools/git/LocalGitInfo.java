package com.s8.tools.git;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import com.s8.tools.props.GitProperties;


// -------------------------------------------------------------------------
// Local git
// -------------------------------------------------------------------------

/**
 * Snapshot of a local git checkout.
 *
 * <p>
 * The commit, the branch and the origin URL are read straight from the
 * repository files (<code>.git/HEAD</code>, <code>.git/refs/...</code>,
 * <code>.git/packed-refs</code>, <code>.git/config</code>): no process is
 * started. If the layout is not one this class understands (reftable storage,
 * config includes, URL rewrites, unborn branch, ...) it falls back to the git
 * binary.
 * </p>
 *
 * <p>
 * {@link #isDirty()} and {@link #describe()} have no file equivalent: they need
 * git to compare the index with the working tree or to walk the tags. They
 * shell out to git, but only when first asked, and the answer is kept.
 * </p>
 *
 * <p>
 * Known difference with <code>git remote get-url</code>:
 * <code>url.&lt;base&gt;.insteadOf</code> rewrites declared in the user-level
 * or system-level git config are not applied to {@link #originUrl}.
 * </p>
 */
public final class LocalGitInfo {


	public final static String MAIN_BRANCH = "main";

	public final static String DETACHED = "DETACHED";

	private final static String HEADS_PREFIX = "refs/heads/";

	private final static int SHORT_SHA_LENGTH = 7;


	public final String fullSha;
	public final String shortSha;
	public final String branch;
	public final Optional<String> originUrl;

	private final Path repoDir;

	/** lazily computed (see {@link #isDirty()}) */
	private Boolean dirty;

	/** lazily computed (see {@link #describe()}) */
	private String describe;


	private LocalGitInfo(Path repoDir, String fullSha, String branch, Optional<String> originUrl) {
		this.repoDir = repoDir;
		this.fullSha = fullSha;
		this.shortSha = fullSha.length() > SHORT_SHA_LENGTH ? fullSha.substring(0, SHORT_SHA_LENGTH) : fullSha;
		this.branch = branch;
		this.originUrl = originUrl;
	}


	public GitProperties extractProperties() {
		return new GitProperties(originUrl.get(), branch, fullSha);
	}


	public boolean isMainBranch() {
		return MAIN_BRANCH.equals(branch);
	}


	/**
	 *
	 * @param repoDir a directory inside a git checkout
	 * @return
	 * @throws IOException if <code>repoDir</code> is not a git checkout, or has
	 *                     no commit yet
	 */
	public static LocalGitInfo read(Path repoDir) throws IOException {
		LocalGitInfo info = null;
		try {
			info = readFromFiles(repoDir);
		}
		catch (IOException e) {
			// unreadable repository files: let git have a go (and report the error)
		}
		return info != null ? info : readFromGit(repoDir);
	}



	// ---------------------------------------------------------------------
	// Lazy part (needs the git binary)
	// ---------------------------------------------------------------------

	/**
	 * Has the working tree uncommitted changes (untracked files included)?
	 * Runs <code>git status</code> the first time it is called.
	 *
	 * @return
	 */
	public synchronized boolean isDirty() {
		if(dirty == null) {
			try {
				dirty = !git(repoDir, "status", "--porcelain").isBlank();
			}
			catch (IOException e) {
				dirty = describe().endsWith("-dirty");
			}
		}
		return dirty;
	}


	/**
	 * The usual "version string" (nearest tag + distance). Runs
	 * <code>git describe</code> the first time it is called.
	 *
	 * @return
	 */
	public synchronized String describe() {
		if(describe == null) {
			try {
				describe = git(repoDir, "describe", "--tags", "--always", "--dirty");
			}
			catch (IOException e) {
				describe = shortSha;
			}
		}
		return describe;
	}



	// ---------------------------------------------------------------------
	// Fast path: read the repository files
	// ---------------------------------------------------------------------

	/**
	 *
	 * @param repoDir
	 * @return <code>null</code> if the repository cannot be understood from its
	 *         files alone (caller must then ask git)
	 * @throws IOException
	 */
	private static LocalGitInfo readFromFiles(Path repoDir) throws IOException {

		Path gitDir = findGitDir(repoDir);
		if(gitDir == null) { return null; }

		/* linked worktree: refs and config live in the main repository */
		Path commonDir = gitDir;
		Path commonDirFile = gitDir.resolve("commondir");
		if(Files.isRegularFile(commonDirFile)) {
			commonDir = gitDir.resolve(Files.readString(commonDirFile).trim()).normalize();
		}

		Path headFile = gitDir.resolve("HEAD");
		if(!Files.isRegularFile(headFile)) { return null; }
		String head = Files.readString(headFile).trim();

		String branch, fullSha;
		if(head.startsWith("ref:")) {
			String ref = head.substring("ref:".length()).trim();
			if(!ref.startsWith(HEADS_PREFIX)) { return null; }
			branch = ref.substring(HEADS_PREFIX.length());
			fullSha = resolveRef(commonDir, ref);
		}
		else {
			branch = DETACHED;
			fullSha = head;
		}
		if(fullSha == null || !isSha(fullSha)) { return null; }

		Optional<String> originUrl = readOriginUrl(commonDir.resolve("config"));
		if(originUrl == null) { return null; }

		return new LocalGitInfo(repoDir, fullSha, branch, originUrl);
	}


	/**
	 * Walk up from <code>dir</code> to the directory holding <code>.git</code>,
	 * as git does.
	 *
	 * @param dir
	 * @return the git directory, <code>null</code> if none
	 * @throws IOException
	 */
	private static Path findGitDir(Path dir) throws IOException {
		for(Path current = dir.toAbsolutePath().normalize(); current != null; current = current.getParent()) {
			Path dotGit = current.resolve(".git");
			if(Files.isDirectory(dotGit)) {
				return dotGit;
			}
			else if(Files.isRegularFile(dotGit)) {
				/* linked worktree or submodule: ".git" is a pointer file */
				String pointer = Files.readString(dotGit).trim();
				if(!pointer.startsWith("gitdir:")) { return null; }
				return current.resolve(pointer.substring("gitdir:".length()).trim()).normalize();
			}
		}
		return null;
	}


	/**
	 *
	 * @param commonDir
	 * @param ref       full ref name (ex: <code>refs/heads/main</code>)
	 * @return the commit the ref points to, <code>null</code> if not found
	 * @throws IOException
	 */
	private static String resolveRef(Path commonDir, String ref) throws IOException {

		/* loose ref first: it takes precedence over packed-refs */
		Path looseFile = commonDir.resolve(ref);
		if(Files.isRegularFile(looseFile)) {
			return Files.readString(looseFile).trim();
		}

		Path packedFile = commonDir.resolve("packed-refs");
		if(Files.isRegularFile(packedFile)) {
			String suffix = " " + ref;
			for(String line : Files.readAllLines(packedFile)) {
				if(line.endsWith(suffix) && !line.startsWith("#") && !line.startsWith("^")) {
					return line.substring(0, line.length() - suffix.length()).trim();
				}
			}
		}
		return null;
	}


	private static boolean isSha(String text) {
		/* 40 = SHA-1, 64 = SHA-256 */
		if(text.length() != 40 && text.length() != 64) { return false; }
		for(int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if(!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) { return false; }
		}
		return true;
	}


	/**
	 * Read <code>remote.origin.url</code> from the repository config file.
	 *
	 * @param configFile
	 * @return empty if there is no origin remote, <code>null</code> if the config
	 *         uses features only git can resolve (includes, URL rewrites)
	 * @throws IOException
	 */
	private static Optional<String> readOriginUrl(Path configFile) throws IOException {
		if(!Files.isRegularFile(configFile)) { return null; }

		String url = null;
		boolean isInOrigin = false;

		for(String rawLine : Files.readAllLines(configFile)) {
			String line = rawLine.trim();
			if(line.isEmpty() || line.startsWith("#") || line.startsWith(";")) { continue; }

			if(line.startsWith("[")) {
				int end = line.indexOf(']');
				if(end < 0) { return null; }
				String header = line.substring(1, end).trim();

				/* section name is case-insensitive, sub-section (in quotes) is not */
				int quote = header.indexOf('"');
				String section = (quote < 0 ? header : header.substring(0, quote)).trim().toLowerCase();
				String subSection = null;
				if(quote >= 0) {
					int endQuote = header.lastIndexOf('"');
					if(endQuote <= quote) { return null; }
					subSection = header.substring(quote + 1, endQuote);
				}

				if(section.equals("include") || section.equals("includeif") || section.equals("url")) {
					return null;
				}
				isInOrigin = section.equals("remote") && "origin".equals(subSection);

				/* a variable may follow the header on the same line */
				line = line.substring(end + 1).trim();
				if(line.isEmpty()) { continue; }
			}

			if(isInOrigin && url == null) {
				int equal = line.indexOf('=');
				if(equal > 0 && line.substring(0, equal).trim().equalsIgnoreCase("url")) {
					url = parseConfigValue(line.substring(equal + 1));
				}
			}
		}
		return Optional.ofNullable(url);
	}


	/**
	 * Strip quotes, escapes and trailing comment off a config value.
	 *
	 * @param raw
	 * @return
	 */
	private static String parseConfigValue(String raw) {
		StringBuilder b = new StringBuilder();
		boolean isQuoted = false;
		int significantLength = 0;
		for(int i = 0; i < raw.length(); i++) {
			char c = raw.charAt(i);
			if(c == '\\' && i + 1 < raw.length()) {
				char escaped = raw.charAt(++i);
				switch(escaped) {
				case 'n' : b.append('\n'); break;
				case 't' : b.append('\t'); break;
				default : b.append(escaped); break;
				}
				significantLength = b.length();
			}
			else if(c == '"') {
				isQuoted = !isQuoted;
				significantLength = b.length();
			}
			else if(!isQuoted && (c == '#' || c == ';')) {
				break;
			}
			else {
				b.append(c);
				if(isQuoted || !Character.isWhitespace(c)) { significantLength = b.length(); }
			}
		}
		/* drop unquoted trailing blanks, then unquoted leading ones */
		b.setLength(significantLength);
		return b.toString().stripLeading();
	}



	// ---------------------------------------------------------------------
	// Slow path: shell out to the git binary
	// ---------------------------------------------------------------------

	private static LocalGitInfo readFromGit(Path repoDir) throws IOException {
		String fullSha = git(repoDir, "rev-parse", "HEAD");

		String branch;
		try {
			String symbolic = git(repoDir, "symbolic-ref", "--short", "-q", "HEAD");
			branch = symbolic.isBlank() ? DETACHED : symbolic;
		} catch (IOException e) {
			branch = DETACHED;
		}

		Optional<String> origin;
		try {
			origin = Optional.of(git(repoDir, "remote", "get-url", "origin"));
		} catch (IOException e) {
			origin = Optional.empty();
		}

		return new LocalGitInfo(repoDir, fullSha, branch, origin);
	}


	/**
	 *
	 * @param dir
	 * @param args
	 * @return
	 * @throws IOException
	 */
	private static String git(Path dir, String... args) throws IOException {
		ProcessBuilder pb = new ProcessBuilder();
		pb.command(concat("git", args));
		pb.directory(dir.toFile());
		pb.redirectErrorStream(true);
		Process p = pb.start();
		String out;
		try (BufferedReader r = new BufferedReader(
				new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
			StringBuilder sb = new StringBuilder();
			String line;
			while ((line = r.readLine()) != null) {
				if (sb.length() > 0) sb.append('\n');
				sb.append(line);
			}
			out = sb.toString().trim();
		}


		try {
			int code = p.waitFor();
			if (code != 0) {
				throw new IOException("git " + String.join(" ", args) + " failed (" + code + "): " + out);
			}
			return out;
		}
		catch (InterruptedException e) {
			e.printStackTrace();
			throw new IOException(e.getMessage());
		}

	}


	/**
	 *
	 * @param first
	 * @param rest
	 * @return
	 */
	private static List<String> concat(String first, String... rest) {
		java.util.ArrayList<String> all = new java.util.ArrayList<>();
		all.add(first);
		all.addAll(List.of(rest));
		return all;
	}
}
