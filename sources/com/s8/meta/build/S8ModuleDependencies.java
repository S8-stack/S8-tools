package com.s8.meta.build;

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
	
	private final S8ModuleBuilder moduleBuilder;

	private Map<String, S8ModuleBuilder> deepDependencies = null;
	
	public S8ModuleDependencies(S8BuildContext context, S8ModuleBuilder moduleBuilder) {
		this.context = context;
		this.moduleBuilder = moduleBuilder;
	}
	
	

	/**
	 * 
	 * @return
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public String[] getDirectDependencies() throws S8BuildException, IOException {
		return moduleBuilder.getProperties().getDependencies();
	}
	

	
	
	public final static int MAX_DEPTH = 1024;

	
	private void build() throws S8BuildException, IOException {
		if(deepDependencies == null) {
			deepDependencies = new HashMap<String, S8ModuleBuilder>();
			
			List<String> toBeExplored = new ArrayList<String>(), next;
			for(String dep : getDirectDependencies()) { toBeExplored.add(dep); }
			
			int c = 0;
		
			
			while(!toBeExplored.isEmpty() && c < MAX_DEPTH) {
				next = new ArrayList<String>();
				for(String dep : toBeExplored) {
					if(!deepDependencies.containsKey(dep)) {
						
						S8ModuleBuilder moduleBuilder = context.getModuleBuilder(dep);
						deepDependencies.put(dep, moduleBuilder);
						for(String subDep : moduleBuilder.dependencies.getDirectDependencies()) { next.add(subDep); }
						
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
		build();
		deepDependencies.forEach((key, _) -> consumer.accept(key));
	}
	
	
	public void forEachModule(Consumer<S8ModuleBuilder> consumer) throws S8BuildException, IOException {
		build();
		deepDependencies.forEach((_, value) -> consumer.accept(value));
	}
	
	
	/**
	 * 
	 * @return
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public Set<Entry<String, S8ModuleBuilder>> set() throws S8BuildException, IOException{
		build();
		return deepDependencies.entrySet();
	}
	
	
	/**
	 * 
	 * @return
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public void forEach(BiConsumer<String, S8ModuleBuilder> consumer) throws S8BuildException, IOException{
		build();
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
	public boolean isBuildable() throws S8BuildException, IOException {
		
		/* build dependencencies */
		build();
		
		BuildPolicy policy = context.getPolicy();
		
		for(S8ModuleBuilder moduleBuilder : deepDependencies.values()) { 
			
			/* build a module requires -at least- that every dependencies have been built */
			if(moduleBuilder.hasDevSources() && policy.isBuildingRequired(moduleBuilder)) {
				if(moduleBuilder.isBuilt()) { return false; } /* otherwise, ok */
			}
			/* BUT (not the end of the story), might has well require that the dependencies are freshly built */
			/* -- || policy.isBuildingRequired(moduleBuilder) */
			else {
				if(!moduleBuilder.hasProdClasses()) { return false; } /* otherwise, ok */
			}
		}
		return true;
	}
	
}
