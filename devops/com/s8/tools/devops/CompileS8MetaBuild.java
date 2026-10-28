 package com.s8.tools.devops;

import java.io.IOException;

import com.s8.tools.BuildPolicy;
import com.s8.tools.S8BuildContext;
import com.s8.tools.S8BuildException;
import com.s8.tools.S8StackBuilder;
import com.s8.tools.cmd.S8CmdException;

public class CompileS8MetaBuild {

	
	/**
	 * 
	 * @param args
	 * @throws IOException
	 * @throws S8CmdException
	 * @throws S8BuildException
	 * @throws com.s8.tools.tools.S8BuildException 
	 */
	public static void main(String[] args) throws IOException, S8CmdException, S8BuildException {
		
		

		S8BuildContext context = new S8BuildContext();
		//S8BuildContext context = new S8BuildContext(BuildPolicy.LAZY_BUILD);
		
		S8StackBuilder stackBuilder = new S8StackBuilder(context, BuildPolicy.FORCE, "S8/S8-tools");
		//S8StackBuilder stackBuilder = new S8StackBuilder(context, BuildPolicy.FORCE, "Qx/Qx-ng-plants-geo2d");
		//S8StackBuilder stackBuilder = new S8StackBuilder("S8-core-web-xenon", true);
		stackBuilder.build();
		
	}

}
