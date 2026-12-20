package com.s8.tools;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.s8.tools.agent.LocalServerAgent;
import com.s8.tools.cmd.S8CmdException;
import com.s8.tools.env.S8Env;
import com.s8.tools.exec.ExecGenerator;
import com.s8.tools.git.CodebaseUpdater;

/**
 * Command line entry point (see cli/s8-tools)
 */
public class S8Tools {

	public final static String USAGE = """
			Usage: s8-tools <verb> ...

			Verbs:
			  compile [options] <module>...   Build the modules and their dependencies
			  start <repository>              Run the repository's _exec.sh
			  stop                            Stop the local server
			  update-codebase                 Run git pull on all the repositories of the codebase

			  -h, --help                      Print this help
			""";


	public final static String COMPILE_USAGE = """
			Usage: s8-tools compile [options] <module>...

			Build the modules (by target name, e.g. S8/S8-API) and their dependencies.

			Options:
			  -v, --verbose   Print the build output
			  -l, --lazy      Only build modules that have never been built (BuildPolicy.MINIMAL)
			  -h, --help      Print this help
			""";


	public final static String START_USAGE = """
			Usage: s8-tools start <repository> [argument...]

			Run bash on the repository's _exec.sh in the prod stack
			(for example Qx/Qx-ng-plants-geo2d). Arguments after the
			repository are passed to the script.

			  -h, --help      Print this help
			""";


	public final static String STOP_USAGE = """
			Usage: s8-tools stop

			Stop the local server.
			""";


	public final static String UPDATE_CODEBASE_USAGE = """
			Usage: s8-tools update-codebase

			Run git pull on all the repositories of the codebase (the
			directories holding a .git, up to two levels below the
			codebase root). Repositories without an origin remote are
			skipped. Exit status is 1 if a pull has failed.

			  -h, --help      Print this help
			""";


	public static void main(String[] args) {
		if(args.length == 0) { exitWithUsage("missing verb"); }

		String[] rest = Arrays.copyOfRange(args, 1, args.length);
		switch(args[0]) {
		case "compile" -> compile(rest);
		case "start" -> start(rest);
		case "stop" -> stop(rest);
		case "update-codebase" -> updateCodebase(rest);
		case "-h", "--help", "help" -> { System.out.print(USAGE); System.exit(0); }
		default -> exitWithUsage("unknown verb: " + args[0]);
		}
	}


	private static void compile(String[] args) {

		boolean isVerbose = false;
		List<String> targetNames = new ArrayList<>();

		BuildPolicy policy = BuildPolicy.FORCE;
		for(String arg : args) {
			switch(arg) {
			case "-v", "--verbose" -> isVerbose = true;
			case "-l", "--lazy" -> { policy = BuildPolicy.LAZY; }
			case "-h", "--help" -> { System.out.print(COMPILE_USAGE); System.exit(0); }
			default -> {
				if(arg.startsWith("-")) { exitCompileUsage("unknown option: " + arg); }

				/* trailing '/' from shell completion */
				targetNames.add(arg.replaceAll("/+$", ""));
				}
			}
		}
		if(targetNames.isEmpty()) { exitCompileUsage("missing module name"); }


		PrintStream out = System.out;
		if(!isVerbose) { System.setOut(new PrintStream(OutputStream.nullOutputStream())); }

		try {
			S8BuildContext context = new S8BuildContext();
			S8StackBuilder stackBuilder = new S8StackBuilder(context, policy, targetNames.toArray(String[]::new));
			stackBuilder.build();
		}
		catch (IOException | S8CmdException | S8BuildException exception) {
			System.setOut(out);
			if(isVerbose) { exception.printStackTrace(); }
			System.err.println("s8-tools: build failed: " + exception.getMessage());
			System.exit(1);
		}

		System.setOut(out);
		System.out.println("✓ " + String.join(", ", targetNames) + " up to date");
	}


	private static void start(String[] args) {
		if(args.length == 0) { exitStartUsage("missing repository"); }
		switch(args[0]) {
		case "-h", "--help" -> { System.out.print(START_USAGE); System.exit(0); }
		default -> {
			if(args[0].startsWith("-")) { exitStartUsage("unknown option: " + args[0]); }
		}
		}

		String repository = args[0].replaceAll("/+$", "");
		if(repository.isEmpty()) { exitStartUsage("missing repository"); }

		Path prodRoot = S8Env.LOCAL.getStackRootPath();
		if(prodRoot == null) {
			System.err.println("s8-tools: prod stack is not configured");
			System.exit(1);
		}
		prodRoot = prodRoot.normalize();

		Path script = prodRoot.resolve(repository).resolve(ExecGenerator.BASH_FILENAME).normalize();
		if(!script.startsWith(prodRoot)) { exitStartUsage("invalid repository: " + repository); }
		if(!Files.isRegularFile(script)) {
			System.err.println("s8-tools: missing " + script);
			System.exit(1);
		}

		List<String> command = new ArrayList<>();
		command.add("bash");
		command.add(script.toString());
		command.addAll(Arrays.asList(args).subList(1, args.length));

		Process process;
		try {
			ProcessBuilder builder = new ProcessBuilder(command);
			builder.inheritIO();
			builder.directory(script.getParent().toFile());
			process = builder.start();
		}
		catch (IOException exception) {
			System.err.println("s8-tools: start failed: " + exception.getMessage());
			System.exit(1);
			return;
		}

		try {
			System.exit(process.waitFor());
		}
		catch (InterruptedException exception) {
			process.destroy();
			Thread.currentThread().interrupt();
			System.err.println("s8-tools: start interrupted");
			System.exit(1);
		}
	}


	private static void stop(String[] args) {
		for(String arg : args) {
			switch(arg) {
			case "-h", "--help" -> { System.out.print(STOP_USAGE); System.exit(0); }
			default -> exitStopUsage("unexpected argument: " + arg);
			}
		}

		if(!new LocalServerAgent().requestShutdown()) { System.exit(1); }
	}


	private static void updateCodebase(String[] args) {
		for(String arg : args) {
			switch(arg) {
			case "-h", "--help" -> { System.out.print(UPDATE_CODEBASE_USAGE); System.exit(0); }
			default -> exitUpdateCodebaseUsage("unexpected argument: " + arg);
			}
		}

		Path codebaseRoot = S8Env.LOCAL.getCodebaseRootPath();
		if(codebaseRoot == null) {
			System.err.println("s8-tools: codebase is not configured");
			System.exit(1);
		}

		try {
			if(!CodebaseUpdater.update(codebaseRoot.normalize(), System.out)) { System.exit(1); }
		}
		catch (IOException exception) {
			System.err.println("s8-tools: update-codebase failed: " + exception.getMessage());
			System.exit(1);
		}
	}


	private static void exitWithUsage(String message) {
		System.err.println("s8-tools: " + message);
		System.err.print(USAGE);
		System.exit(2);
	}


	private static void exitCompileUsage(String message) {
		System.err.println("s8-tools: " + message);
		System.err.print(COMPILE_USAGE);
		System.exit(2);
	}


	private static void exitStartUsage(String message) {
		System.err.println("s8-tools: " + message);
		System.err.print(START_USAGE);
		System.exit(2);
	}


	private static void exitStopUsage(String message) {
		System.err.println("s8-tools: " + message);
		System.err.print(STOP_USAGE);
		System.exit(2);
	}


	private static void exitUpdateCodebaseUsage(String message) {
		System.err.println("s8-tools: " + message);
		System.err.print(UPDATE_CODEBASE_USAGE);
		System.exit(2);
	}
}
