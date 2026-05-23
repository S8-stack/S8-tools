package com.s8.meta.build;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import com.s8.meta.build.props.S8ModuleBuildProps;
import com.s8.meta.env.environment.S8Env;
import com.s8.meta.env.environment.S8Mode;

public class S8BuildContext {

	private final Map<String, S8ModuleBuilder> map = new HashMap<>();


	private final boolean isRebuildForced;


	public S8BuildContext(boolean isRebuildForced) {
		super();
		this.isRebuildForced = isRebuildForced;
	}





	/**
	 * 
	 * @param targetName
	 * @return
	 * @throws S8BuildException
	 * @throws IOException
	 */
	public S8ModuleBuilder get(String targetName) throws S8BuildException, IOException {
		S8ModuleBuilder moduleBuilder = map.get(targetName);
		if(moduleBuilder == null) {

			moduleBuilder = build(targetName);
			map.put(targetName, moduleBuilder);
		}
		return moduleBuilder;
	}



	private S8ModuleBuilder build(String targetName) throws S8BuildException, IOException {

		/* determine if building module is required */
		if(hasDevSources(targetName)) {
			S8ModuleBuildProps props = S8ModuleBuildProps.load(S8Mode.DEV, targetName);
			boolean isBuildRequired = false;
			if(isRebuildForced) {
				isBuildRequired = true;
			}
			else {
				isBuildRequired = !hasProdClasses(targetName);
			}
			return new S8ModuleBuilder(this, targetName, props, isBuildRequired);
		}
		else if(hasProdClasses(targetName)) {
			S8ModuleBuildProps props = S8ModuleBuildProps.load(S8Mode.PROD, targetName);
			boolean isBuildRequired = false;
			return new S8ModuleBuilder(this, targetName, props, isBuildRequired);
		}
		else {
			throw new S8BuildException("Missing dependency : "+targetName);
		}
	}


	/**
	 * 
	 * @return
	 */
	public static boolean hasDevSources(String target) {
		return isDirectoryExisting(S8Env.LOCAL.getDevRootPath().resolve(target));
	}


	/**
	 * 
	 * @return
	 */
	public static boolean hasProdClasses(String target) {
		return isDirectoryExisting(S8Env.LOCAL.getProdRootPath().resolve(target));
	}


	/**
	 * 
	 * @param path
	 * @return
	 */
	public static boolean isDirectoryExisting(Path path) {
		return Files.exists(path) && Files.isDirectory(path);
	}





	public boolean isRebuildForced() {
		return isRebuildForced;
	}





}
