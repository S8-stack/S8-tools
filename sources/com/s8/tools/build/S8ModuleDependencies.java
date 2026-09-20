package com.s8.tools.build;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class S8ModuleDependencies {


	private final S8BuildContext context;

	private final S8ModuleHandler moduleHandler;

	private Map<String, S8ModuleHandler> deepDependencies = null;

	public S8ModuleDependencies(S8BuildContext context, S8ModuleHandler moduleBuilder) {
		this.context = context;
		this.moduleHandler = moduleBuilder;
	}



	/**
	 * 
	 * @return
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public String[] getDirectDependencies() throws S8BuildException, IOException {
		return moduleHandler.getDirectDependencies();
	}




	public final static int MAX_DEPTH = 1024;


	private class DependencyLink {
		public final String name;
		public final String initiator;
		public DependencyLink(String name, String initiator) {
			super();
			this.name = name;
			this.initiator = initiator;
		}
	}

	private void explore() throws S8BuildException, IOException {
		if(deepDependencies == null) {
			deepDependencies = new HashMap<String, S8ModuleHandler>();

			List<DependencyLink> toBeExplored = new ArrayList<DependencyLink>(), next;
			for(String dep : getDirectDependencies()) { toBeExplored.add(new DependencyLink(dep, moduleHandler.targetName)); }

			int c = 0;


			while(!toBeExplored.isEmpty() && c < MAX_DEPTH) {
				next = new ArrayList<DependencyLink>();
				for(DependencyLink dep : toBeExplored) {
					if(!deepDependencies.containsKey(dep.name)) {

						S8ModuleHandler moduleBuilder = context.getModuleBuilder(dep.name, dep.initiator);
						deepDependencies.put(dep.name, moduleBuilder);
						for(String subDep : moduleBuilder.dependencies.getDirectDependencies()) { next.add(new DependencyLink(subDep, dep.name)); }

					}
				}
				toBeExplored = next;
				c++;
			}

			if(c == MAX_DEPTH) {
				throw new S8BuildException("Dependency graph is weird...");
			}
		}
	}

	public void forEachTargetName(Consumer<String> consumer) throws S8BuildException, IOException {
		explore();
		deepDependencies.forEach((key, _) -> consumer.accept(key));
	}


	public void forEachModule(Consumer<S8ModuleHandler> consumer) throws S8BuildException, IOException {
		explore();
		deepDependencies.forEach((_, value) -> consumer.accept(value));
	}


	/**
	 * 
	 * @return
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public Set<Entry<String, S8ModuleHandler>> set() throws S8BuildException, IOException{
		explore();
		return deepDependencies.entrySet();
	}


	/**
	 * 
	 * @return
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public void forEach(BiConsumer<String, S8ModuleHandler> consumer) throws S8BuildException, IOException{
		explore();
		deepDependencies.forEach(consumer);
	}


	public int getNumber() {
		return deepDependencies.size();
	}

	/**
	 * 
	 * @return
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public boolean areValid() throws S8BuildException, IOException {

		/* build dependencencies */
		explore(); 

		BuildPolicy policy = context.getPolicy();

		for(S8ModuleHandler moduleBuilder : deepDependencies.values()) { 
			if(!policy.isBuildValid(moduleBuilder)) { return false; } /* otherwise, ok */
		} 

		return true;
	}

}
