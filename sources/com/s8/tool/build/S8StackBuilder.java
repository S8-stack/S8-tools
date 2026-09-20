package com.s8.tool.build;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

import com.s8.tool.build.cmd.S8CmdException;
import com.s8.tool.build.git.LocalGitInfo;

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


		BuildPolicy policy = context.getPolicy();
		int iStep = 0;
		while (!toBuild.isEmpty() && iStep++ < MAX_NB_DEPENDENCIES_STEPS) {
			S8ModuleHandler moduleHandler = toBuild.poll();
			if(!policy.isBuildValid(moduleHandler)) {
				if(moduleHandler.targetName.equals("S8-meta-env")) {
					System.out.print("S8-meta-env");
				}
				if (moduleHandler.isBuildable()) {
					moduleHandler.build();
				} 
				else { /* requeue */
					toBuild.add(moduleHandler);
				}
			}

		}

		if(iStep >= MAX_NB_DEPENDENCIES_STEPS) {
			throw new S8BuildException("Failed to resolve dependencies of the following modules (circular depdendencies?) : \n\n" + generateTrace(toBuild, policy));
		}
	}







	private static String generateTrace(Queue<S8ModuleHandler> queue, BuildPolicy policy) throws S8BuildException, IOException {
		StringBuilder b = new StringBuilder();
		
		
		boolean isFirst = true;
		
		
		for(S8ModuleHandler m : queue) { 
			if(!isFirst) { b.append(", "); }
			b.append(m.targetName);
			
			b.append("Problem with dependencies: \n");
			m.dependencies.forEach((name, dependency) -> {
				if(!policy.isBuildValid(dependency)) {
					b.append(name);
					b.append(":\n");

					b.append("\t - git status of the dev code:");
					b.append(displayGitInfo(dependency.getGitInfo()));
					b.append("\n");
					
					b.append("\t - git status of the prod code code:");
					b.append(dependency.getBuiltProperties().getBranch());
					b.append(" [");
					b.append(dependency.getBuiltProperties().getVersion());
					b.append("]\n");
					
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
