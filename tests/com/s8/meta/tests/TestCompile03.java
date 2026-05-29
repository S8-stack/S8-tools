package com.s8.meta.tests;

import java.io.IOException;
import java.nio.file.Path;

import com.s8.meta.build.S8BuildException;
import com.s8.meta.build.S8StackBuilder;
import com.s8.meta.build.cmd.S8CmdException;

public class TestCompile03 {

	
	/**
	 * 
	 * @param args
	 * @throws IOException
	 * @throws S8CmdException
	 * @throws S8BuildException
	 */
	public static void main(String[] args) throws IOException, S8CmdException, S8BuildException {
		
		
		/* target */
		//for(String target : targets) { new S8ModuleBuilder(target).build(); }
		
		S8StackBuilder stackBuilder = new S8StackBuilder("AV-app", true);
		//S8StackBuilder stackBuilder = new S8StackBuilder("S8-core-web-xenon", true);
		stackBuilder.build();

		stackBuilder.getRootModuleBuilder().bash().generateExec(Path.of("/Users/pc/qx/s8/exec.sh"));
	}

}
