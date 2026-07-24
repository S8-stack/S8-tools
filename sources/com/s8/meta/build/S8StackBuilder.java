package com.s8.meta.build;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

import com.s8.meta.build.cmd.S8CmdException;

public class S8StackBuilder {


	private final S8BuildContext context;


	private final Set<String> requiredTargetNameSet = new HashSet<>();



	/**
	 * 
	 * @param rootTargetName
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public S8StackBuilder(S8BuildContext context, String... requiredTargetNames) throws S8BuildException, IOException {
		super();
		this.context = context;
		for(String targetName : requiredTargetNames) { requiredTargetNameSet.add(targetName); }
	}



	public final static int MAX_NB_DEPENDENCIES_STEPS = 8192;


	/**
	 * 
	 * @throws IOException
	 * @throws S8CmdException
	 * @throws S8BuildException
	 */
	public void build() throws IOException, S8CmdException, S8BuildException {

		Queue<S8ModuleBuilder> unbuilt = new LinkedList<>();

		BuildPolicy policy = context.getPolicy();

		requiredTargetNameSet.forEach(targetName -> {
			try {
				S8ModuleBuilder moduleBuilder = context.getModuleBuilder(targetName);
				if(moduleBuilder != null) {

					/* moduleBuilder is mandatpry to built */
					unbuilt.add(moduleBuilder);

					/* add dependencies */

					moduleBuilder.dependencies.forEachModule(dependency -> {
						if(policy.isBuildingRequired(dependency)) { unbuilt.add(dependency); }
					});
				}
			} catch (S8BuildException | IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}

		});


		int iStep = 0;
		while (!unbuilt.isEmpty() && iStep++ < MAX_NB_DEPENDENCIES_STEPS) {
			S8ModuleBuilder moduleBuilder = unbuilt.poll();
			if(requiredTargetNameSet.contains(moduleBuilder.targetName) || policy.isBuildingRequired(moduleBuilder)) {
				if (moduleBuilder.isBuildable()) {
					moduleBuilder.build();
				} 
				else if (!moduleBuilder.isBuilt()) {
					unbuilt.add(moduleBuilder);
				}	
			}
		}

		if(iStep >= MAX_NB_DEPENDENCIES_STEPS) {
			throw new S8BuildException("Failed to resolve dependencies of the following modules (circular depdendencies?) : " + generateTrace(unbuilt));
		}
	}







	private static String generateTrace(Queue<S8ModuleBuilder> queue) throws S8BuildException, IOException {
		StringBuilder b = new StringBuilder();
		boolean isFirst = true;
		for(S8ModuleBuilder m : queue) { 
			if(!isFirst) { b.append(", "); }
			b.append(m.targetName);
			m.dependencies.forEach((name, dependency) -> {
				b.append(name);
				b.append(":\n");
				
				b.append("\t - isBuilt:");
				b.append(dependency.isBuilt());
				b.append("\n");
				
				b.append("\t - isBuildable:");
				try {
					b.append(dependency.isBuildable());
				} catch (S8BuildException | IOException e) {
					e.printStackTrace();
				}
				b.append("\n\n");
				
			});
			isFirst = false;
		}
		return b.toString();
	}


}
