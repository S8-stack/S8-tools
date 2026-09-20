package com.s8.tools.io;

import java.nio.file.Files;
import java.nio.file.Path;

import com.s8.meta.aluminium.environment.S8Env;

public class IoUtilities {
	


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



}
