package com.s8.tool.build.classpath;

import java.io.IOException;
import java.util.Map.Entry;

import com.s8.meta.env.environment.S8Env;
import com.s8.tool.build.S8BuildException;
import com.s8.tool.build.S8ModuleDependencies;
import com.s8.tool.build.S8ModuleHandler;

public class ClassPathGen {

	
	public final S8ModuleHandler moduleBuilder;
	
	
	


	public ClassPathGen(S8ModuleHandler moduleBuilder) {
		super();
		this.moduleBuilder = moduleBuilder;
	}


	public String buildClassPath() throws S8BuildException, IOException {
		
		S8ModuleDependencies dependencies = moduleBuilder.dependencies;
		
		StringBuilder classPathBuilder = new StringBuilder();

		int n = dependencies.getNumber(), i = 0;
		
		for (Entry<String, S8ModuleHandler> entry : dependencies.set()) {

			String dependencyTargetName = entry.getKey();
			
			String dependencyPath = S8Env.LOCAL.getProdRootPath().resolve(dependencyTargetName)
					.resolve(S8ModuleHandler.STACK_CLASSES_PATHNAME).resolve(dependencyTargetName + S8ModuleHandler.JAR_EXTENSION).toString();

			classPathBuilder.append(dependencyPath);
			if (i < n - 1) {
				classPathBuilder.append(":");
			}
			i++;
		}
		return classPathBuilder.toString();
	}
}
