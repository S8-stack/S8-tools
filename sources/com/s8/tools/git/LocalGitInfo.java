package com.s8.tools.git;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import com.s8.tools.props.GitProperties;


// -------------------------------------------------------------------------
// Local git (shells out to the git binary)
// -------------------------------------------------------------------------

public final class LocalGitInfo {
	
	
	public final static String MAIN_BRANCH = "main";

	public final String fullSha;
	public final String shortSha;
	public final String branch;
	public final String describe;
	public final boolean dirty;
	public final Optional<String> originUrl;

	private LocalGitInfo(String fullSha, String shortSha, String branch,
			String describe, boolean dirty, Optional<String> originUrl) {
		this.fullSha = fullSha;
		this.shortSha = shortSha;
		this.branch = branch;
		this.describe = describe;
		this.dirty = dirty;
		this.originUrl = originUrl;
	}
	
	
	public GitProperties extractProperties() {
		return new GitProperties(originUrl.get(), branch, fullSha);
	}

	public static LocalGitInfo read(Path repoDir) throws IOException {
		String fullSha = git(repoDir, "rev-parse", "HEAD");
		String shortSha = git(repoDir, "rev-parse", "--short", "HEAD");

		String branch;
		try {
			String symbolic = git(repoDir, "symbolic-ref", "--short", "-q", "HEAD");
			branch = symbolic.isBlank() ? "DETACHED" : symbolic;
		} catch (IOException e) {
			branch = "DETACHED";
		}

		String describe;
		try {
			describe = git(repoDir, "describe", "--tags", "--always", "--dirty");
		} catch (IOException e) {
			describe = shortSha;
		}

		boolean dirty;
		try {
			String status = git(repoDir, "status", "--porcelain");
			dirty = !status.isBlank();
		} catch (IOException e) {
			dirty = describe.endsWith("-dirty");
		}

		Optional<String> origin;
		try {
			origin = Optional.of(git(repoDir, "remote", "get-url", "origin"));
		} catch (IOException e) {
			origin = Optional.empty();
		}

		return new LocalGitInfo(fullSha, shortSha, branch, describe, dirty, origin);
	}

	
	public boolean isMainBranch() {
		return MAIN_BRANCH.equals(branch);
	}

	/**
	 * 
	 * @param dir
	 * @param args
	 * @return
	 * @throws IOException
	 * @throws InterruptedException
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