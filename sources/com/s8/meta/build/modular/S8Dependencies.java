package com.s8.meta.build.modular;

import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleDescriptor.Requires;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;

import com.s8.meta.env.modular.S8Module;
import com.s8.meta.env.modular.S8ModuleException;
import com.s8.meta.env.modular.S8ModuleUtilities;

/**
 * 
 */
class S8Dependencies {
	

	private final Module module;
	
	private Map<String, S8Module> dependencies;
	
	public S8Dependencies(Module module) {
		super();
		this.module = module;
	}
	

	/**
	 * key : dependency module java name
	 * value : the unique S8Module
	 * @param consumer
	 */
	public void traverse(BiConsumer<String, S8Module> consumer) {
		discover();
		dependencies.forEach(consumer);
	}
	
	
	private synchronized void discover() {
		
		ModuleDescriptor descriptor = module.getDescriptor();
		
		if (descriptor != null) {
			Set<Requires> requirements = descriptor.requires();
			dependencies = new HashMap<>(requirements.size());


			ModuleLayer bootLayer = ModuleLayer.boot();
			for (Module module : bootLayer.modules()) {
				ModuleDescriptor modDesc = module.getDescriptor();
				if (modDesc != null) {
					System.out.println("Module: " + modDesc.name());
					Set<Requires> modRequires = modDesc.requires();
					if (modRequires.isEmpty()) {
						System.out.println(" - No dependencies.");
					} else {
						for (Requires req : modRequires) {
							System.out.println(" - Requires: " + req.name() + " (Modifiers: " + req.modifiers() + ")");
						}
					}
				}

				requirements.forEach(require -> {
					
					String dependencyJavaName = require.name();
					Optional<Module> optional = bootLayer.findModule(dependencyJavaName);
					if(!optional.isEmpty()) {
						
						Module dependency = optional.get();
						
						try {
							
							S8Module s8Module = S8ModuleUtilities.retrieveS8Counterpart(dependency, false);
							
							dependencies.put(dependencyJavaName, s8Module);
							
						} 
						catch (NoSuchFieldException | SecurityException | IllegalArgumentException | IllegalAccessException e) {
							e.printStackTrace();
						} 
						catch (S8ModuleException e) {
							e.printStackTrace();
						}
					}
				});
			}
		}
		else {
			dependencies = new HashMap<>();
			//System.out.println("No module descriptor available (unnamed module).");
		}
	}
}
