package com.s8.tools.git;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;


/**
 * Runs <code>git pull</code> on every repository of the codebase (see
 * <code>s8-tools update-codebase</code>).
 *
 * <p>
 * The repositories are the directories holding a <code>.git</code>, at most
 * {@link #MAX_DEPTH} levels below the codebase root (the usual layout being
 * <code>&lt;root&gt;/&lt;group&gt;/&lt;repository&gt;</code>). A few pulls
 * run at the same time; results are printed in name order.
 * </p>
 */
public final class CodebaseUpdater {


	/** how deep below the root a repository can be */
	public final static int MAX_DEPTH = 2;

	/** number of pulls running at the same time */
	public final static int PARALLELISM = 8;


	public enum Status {

		UPDATED("↑"), UP_TO_DATE("✓"), SKIPPED("–"), FAILED("✗");

		public final String mark;

		private Status(String mark) { this.mark = mark; }
	}


	/**
	 *
	 * @param name    repository path, relative to the codebase root
	 * @param status
	 * @param message one-line detail, or the full git output for a failure
	 */
	public record Result(String name, Status status, String message) {}


	private CodebaseUpdater() {
	}


	/**
	 * Pull all the repositories under <code>root</code> and print one line per
	 * repository, followed by a summary.
	 *
	 * @param root the codebase root
	 * @param out  where to print the report
	 * @return <code>true</code> if no pull has failed
	 * @throws IOException if the codebase cannot be listed
	 */
	public static boolean update(Path root, PrintStream out) throws IOException {

		List<Path> repositories = listRepositories(root);
		if(repositories.isEmpty()) {
			out.println("no git repository found in " + root);
			return true;
		}

		int width = 0;
		for(Path repository : repositories) {
			width = Math.max(width, root.relativize(repository).toString().length());
		}

		int[] counts = new int[Status.values().length];

		ExecutorService executor = Executors.newFixedThreadPool(PARALLELISM);
		try {
			List<Future<Result>> futures = new ArrayList<>();
			for(Path repository : repositories) {
				futures.add(executor.submit(() -> pull(root, repository)));
			}

			for(Future<Result> future : futures) {
				Result result;
				try {
					result = future.get();
				}
				catch (ExecutionException e) {
					throw new IOException(e.getCause());
				}
				catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					throw new IOException("interrupted");
				}

				counts[result.status.ordinal()]++;
				print(out, result, width);
			}
		}
		finally {
			executor.shutdownNow();
		}

		out.println();
		out.println(repositories.size() + " repositories: "
				+ counts[Status.UPDATED.ordinal()] + " updated, "
				+ counts[Status.UP_TO_DATE.ordinal()] + " already up to date, "
				+ counts[Status.SKIPPED.ordinal()] + " skipped, "
				+ counts[Status.FAILED.ordinal()] + " failed");

		return counts[Status.FAILED.ordinal()] == 0;
	}


	/**
	 *
	 * @param root
	 * @return the repositories under <code>root</code>, sorted by path
	 * @throws IOException
	 */
	public static List<Path> listRepositories(Path root) throws IOException {
		List<Path> repositories = new ArrayList<>();
		collect(root, 0, repositories);
		Collections.sort(repositories);
		return repositories;
	}


	private static void collect(Path directory, int depth, List<Path> repositories) throws IOException {
		if(Files.exists(directory.resolve(".git"))) {
			/* a repository: do not look for nested ones */
			repositories.add(directory);
		}
		else if(depth < MAX_DEPTH) {
			try(DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
				for(Path child : stream) {
					if(Files.isDirectory(child) && !child.getFileName().toString().startsWith(".")) {
						collect(child, depth + 1, repositories);
					}
				}
			}
		}
	}


	private static Result pull(Path root, Path repository) {
		String name = root.relativize(repository).toString();
		try {
			LocalGitInfo before = LocalGitInfo.read(repository);
			if(before.originUrl.isEmpty()) {
				return new Result(name, Status.SKIPPED, "no origin remote");
			}

			ProcessBuilder builder = new ProcessBuilder("git", "pull");
			builder.directory(repository.toFile());
			builder.redirectErrorStream(true);

			/* pulls run side by side, nobody can answer a credentials prompt: fail instead of hanging */
			builder.environment().put("GIT_TERMINAL_PROMPT", "0");

			Process process = builder.start();
			process.getOutputStream().close();
			String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
			int code = process.waitFor();

			if(code != 0) {
				return new Result(name, Status.FAILED, output.isEmpty() ? "git pull failed (" + code + ")" : output);
			}

			LocalGitInfo after = LocalGitInfo.read(repository);
			if(after.fullSha.equals(before.fullSha)) {
				return new Result(name, Status.UP_TO_DATE, "already up to date");
			}
			else {
				return new Result(name, Status.UPDATED, before.shortSha + " -> " + after.shortSha);
			}
		}
		catch (IOException e) {
			return new Result(name, Status.FAILED, String.valueOf(e.getMessage()));
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return new Result(name, Status.FAILED, "interrupted");
		}
	}


	private static void print(PrintStream out, Result result, int width) {
		String[] lines = result.message.split("\n");
		if(lines.length == 1) {
			out.println(result.status.mark + " " + pad(result.name, width) + "  " + lines[0]);
		}
		else {
			/* failure with the whole git output */
			out.println(result.status.mark + " " + result.name);
			for(String line : lines) { out.println("    " + line); }
		}
	}


	private static String pad(String text, int width) {
		StringBuilder b = new StringBuilder(text);
		while(b.length() < width) { b.append(' '); }
		return b.toString();
	}
}
