package com.s8.tools.build;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class S8BuildContext {

	private final Map<String, S8ModuleHandler> map = new HashMap<>();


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
	public S8ModuleHandler getModuleBuilder(String targetName, String initiator) throws S8BuildException, IOException {
		return map.computeIfAbsent(targetName, name -> {
			try {
				return S8ModuleHandler.load(this, targetName, initiator);
				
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
