package com.s8.tools.exec;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import com.s8.tools.S8BuildException;
import com.s8.tools.S8ModuleHandler;
import com.s8.tools.cmd.S8CmdOutput;
import com.s8.tools.cmd.S8CommandLauncher;
import com.s8.tools.env.S8Env;

public class ExecGenerator {
	
	
	public final static String BASH_FILENAME = "_exec.sh";
	

	public final S8ModuleHandler moduleHandler;

	public ExecGenerator(S8ModuleHandler moduleBuilder) {
		this.moduleHandler = moduleBuilder;
	}


	/**
	 * 
	 * @param rootPathname
	 * @param path
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public void generateExecFile() throws S8BuildException, IOException {
		generateExecFile(getDefaultExecFilePath());
	}
	
	
	
	
	
	public Path getDefaultExecFilePath() throws S8BuildException, IOException {
		return moduleHandler.getProdRootPath().resolve(BASH_FILENAME);
	}

	/**
	 * 
	 * @param rootPathname
	 * @param path
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public void generateExecFile(Path path) throws S8BuildException, IOException {
		

		String cmd = generateCommandLine();
		
		Files.deleteIfExists(path);
		Files.writeString(path, cmd, StandardOpenOption.CREATE, StandardOpenOption.WRITE);

		/* make it executable */
		S8CmdOutput chmodOutput = new S8CommandLauncher(path.getParent()).run("chmod", "+x", path.toString());
		if(chmodOutput.exitValue != 0) {
			chmodOutput.print("chmod");
			throw new S8BuildException("Failed to make " + path + " executable");
		}
	}
	
	/**
	 * 
	 * @param rootPathname
	 * @param path
	 * @throws S8BuildException
	 * @throws IOException
	 */
	private String generateCommandLine() throws S8BuildException, IOException {
		
		String rootPathname = S8Env.LOCAL.getProdRootPath().toString();
		
		StringBuilder bashBuilder = new StringBuilder();
		
		
		/* declare bash */
		bashBuilder.append("#!/bin/bash\n\n");
		
		/* arguments */
		bashBuilder.append("# Check if an argument is provided\n");
		bashBuilder.append("if [ $# -eq 0 ]; then\n");
		bashBuilder.append("    echo \"Error: Please provide an argument\"\n");
		bashBuilder.append("    echo \"Usage: $0 <argument>\"\n");
		bashBuilder.append("    exit 1\n");
		bashBuilder.append("fi\n\n");

		
		/* declare root path */
		bashBuilder.append("# Declare root path\n");
		bashBuilder.append("ROOT=\"" + rootPathname + "\"\n\n");
		
		/* declare root path */
		bashBuilder.append("# Build module path\n");
		bashBuilder.append("MODULE_PATH=\"");
		
		String primaryTarget = moduleHandler.targetName;
		
		/* primary */
		bashBuilder.append("$ROOT/"+primaryTarget+"/classes/"+primaryTarget+".jar");
		
		/* and dependencies */
		moduleHandler.dependencies.forEachModule(target -> {
			bashBuilder.append(':');
			bashBuilder.append("$ROOT/"+target+"/classes/"+target+".jar");
		});
		bashBuilder.append("\"\n\n");
		
		/* declare entry point */
		bashBuilder.append("# Main module and class\n");
		bashBuilder.append("MAIN_MODULE=\""+moduleHandler.getBuiltProperties().getJavaName()+"\"\n");
		bashBuilder.append("MAIN_CLASS=\""+moduleHandler.getBuiltProperties().getMainClass()+"\"\n");
		bashBuilder.append('\n');
		

		bashBuilder.append("# Run the Java application\n");
		bashBuilder.append("\"$JAVA_HOME/bin/java\" --module-path \"$MODULE_PATH\" --module \"$MAIN_MODULE/$MAIN_CLASS\" \"$1\"");
		
		String cmd = bashBuilder.toString();
		
		
		return cmd;
		
	}
	
	
	
	public static void writeFile(String content, Path path) throws IOException {
		
		
		/* delete files if exists */
		Files.deleteIfExists(path);
		
		/* <output-section> */
		FileChannel channel = FileChannel.open(path, new OpenOption[]{ 
				StandardOpenOption.WRITE, StandardOpenOption.CREATE
		});
		CharsetEncoder encoder = StandardCharsets.UTF_8.newEncoder();
		CharBuffer charBuffer = CharBuffer.wrap(content.toCharArray());
		ByteBuffer byteBuffer = encoder.encode(charBuffer);
		channel.write(byteBuffer);
		channel.close();
		/* </output-section> */
	}

}
