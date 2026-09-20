package com.s8.meta.tests;

import java.io.IOException;

import com.s8.tool.build.BuildPolicy;
import com.s8.tool.build.S8BuildContext;
import com.s8.tool.build.S8BuildException;
import com.s8.tool.build.S8StackBuilder;
import com.s8.tool.build.cmd.S8CmdException;

public class TestCompile04 {

	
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
		

		S8BuildContext context = new S8BuildContext(BuildPolicy.UPDATE_DEPENDENCIES);
		
		S8StackBuilder stackBuilder = new S8StackBuilder(context, "S8-base-io-JSON");
		//S8StackBuilder stackBuilder = new S8StackBuilder("S8-core-web-xenon", true);
		stackBuilder.build();

		//stackBuilder.getRootModuleBuilder().bash().generateExec(Path.of("/Users/pc/qx/s8/exec.sh"));
	}

}
