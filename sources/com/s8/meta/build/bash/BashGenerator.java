package com.s8.meta.build.bash;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import com.s8.meta.build.S8BuildException;
import com.s8.meta.build.S8ModuleBuilder;
import com.s8.meta.env.environment.S8Env;

public class BashGenerator {

	public final S8ModuleBuilder moduleBuilder;

	public BashGenerator(S8ModuleBuilder moduleBuilder) {
		this.moduleBuilder = moduleBuilder;
	}

	
	public void generateExec(Path path) throws S8BuildException, IOException {
		generate(S8Env.LOCAL.getProdRootPath().toString(), path);
	}
	
	/**
	 * 
	 * @param rootPathname
	 * @param path
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public void generate(String rootPathname, Path path) throws S8BuildException, IOException {
		
		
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
		
		String primaryTarget = moduleBuilder.targetName;
		bashBuilder.append("$ROOT/"+primaryTarget+"/classes/"+primaryTarget+".jar");
		moduleBuilder.dependencies.forEachModule(target -> {
			bashBuilder.append(':');
			bashBuilder.append("$ROOT/"+target+"/classes/"+target+".jar");
		});
		bashBuilder.append("\"\n\n");
		
		/* declare entry point */
		bashBuilder.append("# Main module and class\n");
		bashBuilder.append("MAIN_MODULE=\""+moduleBuilder.getProperties().getJavaName()+"\"\n");
		bashBuilder.append("MAIN_CLASS=\""+moduleBuilder.getProperties().getMainClass()+"\"\n");
		bashBuilder.append('\n');
		

		bashBuilder.append("# Run the Java application\n");
		bashBuilder.append("java --module-path \"$MODULE_PATH\" --module \"$MAIN_MODULE/$MAIN_CLASS\" \"$1\"");
		
		String cmd = bashBuilder.toString();
		
		
		/* <output-section> */
		FileChannel channel = FileChannel.open(path, new OpenOption[]{ 
				StandardOpenOption.WRITE, StandardOpenOption.CREATE
		});
		CharsetEncoder encoder = StandardCharsets.UTF_8.newEncoder();
		CharBuffer charBuffer = CharBuffer.wrap(cmd.toCharArray());
		ByteBuffer byteBuffer = encoder.encode(charBuffer);
		channel.write(byteBuffer);
		channel.close();
		/* </output-section> */
		
	}

}
