package com.s8.tools;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

import com.s8.tools.cmd.S8CmdException;

/**
 * Command line entry point (see cli/s8-compile)
 */
public class S8Tools {

	public final static String USAGE = """
			Usage: s8-compile [options] <module>...

			Build the modules (by target name, e.g. S8-core-web-xenon) and their dependencies.

			Options:
			  -v, --verbose   Print the build output
			  -l, --lazy      Only build modules that have never been built (BuildPolicy.MINIMAL)
			  -h, --help      Print this help
			""";


	public static void main(String[] args) {

		boolean isVerbose = false;
		BuildPolicy policy = BuildPolicy.UPDATE_DEPENDENCIES;
		List<String> targetNames = new ArrayList<>();

		for(String arg : args) {
			switch(arg) {
			case "-v", "--verbose" -> isVerbose = true;
			case "-l", "--lazy" -> policy = BuildPolicy.MINIMAL;
			case "-h", "--help" -> { System.out.print(USAGE); System.exit(0); }
			default -> {
				if(arg.startsWith("-")) { exitWithUsage("unknown option: " + arg); }

				/* trailing '/' from shell completion */
				targetNames.add(arg.replaceAll("/+$", ""));
			}
			}
		}
		if(targetNames.isEmpty()) { exitWithUsage("missing module name"); }


		PrintStream out = System.out;
		if(!isVerbose) { System.setOut(new PrintStream(OutputStream.nullOutputStream())); }

		try {
			S8BuildContext context = new S8BuildContext(policy);
			S8StackBuilder stackBuilder = new S8StackBuilder(context, targetNames.toArray(String[]::new));
			stackBuilder.build();
		}
		catch (IOException | S8CmdException | S8BuildException exception) {
			System.setOut(out);
			if(isVerbose) { exception.printStackTrace(); }
			System.err.println("s8-compile: build failed: " + exception.getMessage());
			System.exit(1);
		}

		System.setOut(out);
		System.out.println("✓ " + String.join(", ", targetNames) + " up to date");
	}


	private static void exitWithUsage(String message) {
		System.err.println("s8-compile: " + message);
		System.err.print(USAGE);
		System.exit(2);
	}
}
