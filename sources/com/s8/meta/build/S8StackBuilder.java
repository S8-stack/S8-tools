package com.s8.meta.build;

import java.io.IOException;
import java.util.LinkedList;
import java.util.Queue;

import com.s8.meta.build.cmd.S8CmdException;

public class S8StackBuilder {

	
	private final S8BuildContext context;

	private final S8ModuleBuilder rootModuleBuilder;
	

	/**
	 * 
	 * @param rootTargetName
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public S8StackBuilder(String rootTargetName, boolean isRebuildForced) throws S8BuildException, IOException {
		super();
		
		context = new S8BuildContext(isRebuildForced);
		rootModuleBuilder = context.get(rootTargetName);
	}




	/**
	 * 
	 * @throws IOException
	 * @throws S8CmdException
	 * @throws S8BuildException
	 */
	public void build() throws IOException, S8CmdException, S8BuildException {

		Queue<S8ModuleBuilder> unbuilt = new LinkedList<>();
		
		unbuilt.add(rootModuleBuilder);
		rootModuleBuilder.dependencies.forEachModule(dependency -> {
			if(dependency.isBuildRequired()) { unbuilt.add(dependency); }
		});
		
		

		while (!unbuilt.isEmpty()) {
			S8ModuleBuilder moduleBuilder = unbuilt.poll();
			if(moduleBuilder.isBuildRequired()) {
				if (moduleBuilder.isBuildable()) {
					moduleBuilder.build();
				} 
				else if (!moduleBuilder.isBuilt()) {
					unbuilt.add(moduleBuilder);
				}	
			}			
		}
	}




	public S8ModuleBuilder getRootModuleBuilder() {
		return rootModuleBuilder;
	}
	
	

}
