package com.s8.tools;

import java.io.IOException;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

import com.s8.tools.cmd.S8CmdException;
import com.s8.tools.git.LocalGitInfo;

public class S8StackBuilder {


	private final S8BuildContext context;
	
	private final BuildPolicy policy;


	private final Set<String> requiredTargetNameSet;



	/**
	 * 
	 * @param rootTargetName
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public S8StackBuilder(S8BuildContext context, BuildPolicy policy, String... requiredTargetNames) throws S8BuildException, IOException {
		super();
		this.context = context;
		this.policy = policy;
		requiredTargetNameSet = Set.of(requiredTargetNames);
	}



	public final static int MAX_NB_DEPENDENCIES_STEPS = 8192;


	/**
	 * 
	 * @throws IOException
	 * @throws S8CmdException
	 * @throws S8BuildException
	 */
	public void build() throws IOException, S8CmdException, S8BuildException {

		Queue<S8ModuleHandler> toBuild = new LinkedList<>();


		requiredTargetNameSet.forEach(targetName -> {
			try {
				S8ModuleHandler moduleHandler = context.getModuleBuilder(targetName, "USER");
				if(moduleHandler != null) {

					/* module whose build is forced (requiredTargetNameSet) */
					toBuild.add(moduleHandler);						

					/* add DEEP dependencies */
					moduleHandler.dependencies.forEachModule(dependency -> toBuild.add(dependency));
				}
				else {
					System.out.println("(!) Module " + targetName + " was not found (and therefore not built).");
				}
			} catch (S8BuildException | IOException e) {
				e.printStackTrace();
			}

		});


		int iStep = 0;
		while (!toBuild.isEmpty() && iStep < MAX_NB_DEPENDENCIES_STEPS) {
			S8ModuleHandler moduleHandler = toBuild.poll();
			if(policy == BuildPolicy.FORCE && requiredTargetNameSet.contains(moduleHandler.targetName)) {
				moduleHandler.build();
			}
			else if(!moduleHandler.isBuildUpToDate()) {
				if (moduleHandler.isBuildable()) {
					moduleHandler.build();
				} 
				else { /* requeue */
					toBuild.add(moduleHandler);
				}
			}
			iStep++;
		}

		if(iStep >= MAX_NB_DEPENDENCIES_STEPS) {
			throw new S8BuildException("Failed to resolve dependencies of the following modules (circular depdendencies?) : \n\n" + generateTrace(toBuild));
		}
	}







	private static String generateTrace(Queue<S8ModuleHandler> queue) throws S8BuildException, IOException {
		StringBuilder b = new StringBuilder();
		
		
		boolean isFirst = true;
		
		
		for(S8ModuleHandler m : queue) { 
			if(!isFirst) { b.append(", "); }
			b.append(m.targetName);
			
			b.append("Problem with dependencies: \n");
			m.dependencies.forEach((name, dependency) -> {
				if(!dependency.isBuildUpToDate()) {
					b.append(name);
					b.append(":\n");

					b.append("\t - git status of the dev code:");
					b.append(displayGitInfo(dependency.getGitInfo()));
					b.append("\n");
					
					dependency.getBuiltProperties().getGitProperties().print(b);
					
					
					b.append("\t - hasClasses:");
					b.append(dependency.hasProdClasses());
					b.append("\n");

					b.append("\t - isBuildable:");
					try {
						b.append(dependency.isBuildable());
					} catch (S8BuildException | IOException e) {
						e.printStackTrace();
					}
					b.append("\n\n");	
				}

			});
			isFirst = false;
		}
		return b.toString();
	}
	
	private static String displayGitInfo(LocalGitInfo gitInfo) {
		return gitInfo.branch + " [ " + gitInfo.fullSha + "]";
	}


}
