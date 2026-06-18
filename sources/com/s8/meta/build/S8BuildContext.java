package com.s8.meta.build;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class S8BuildContext {

	private final Map<String, S8ModuleBuilder> map = new HashMap<>();


	private BuildPolicy policy;


	public S8BuildContext(BuildPolicy policy) {
		super();
		this.policy = policy;
	}


	
	



	/**
	 * 
	 * @param targetName
	 * @return
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public S8ModuleBuilder getModuleBuilder(String targetName) throws S8BuildException, IOException {
		return map.computeIfAbsent(targetName, name -> {
			try {
				return S8ModuleBuilder.build(this,targetName);
			} catch (S8BuildException | IOException e) {
				e.printStackTrace();
				return null;
			}
		});
	}



	public BuildPolicy getPolicy() {
		return policy;
	}



}
