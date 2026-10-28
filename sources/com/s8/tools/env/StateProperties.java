package com.s8.tools.env;

import java.nio.file.Path;
import java.util.Properties;


/**
 * 
 */
public class StateProperties {
	
	public final static String ROOT_PATHNAME_KEY = ".root";
	
	
	
	public static StateProperties parse(Properties properties, Mode mode) {
		
		String pathname;
		
		pathname = properties.getProperty(mode.key + ROOT_PATHNAME_KEY);
		Path stackPath = pathname != null ? Path.of(pathname) : null;
		
		/*
		pathname = properties.getProperty(mode.key + CONFIG_PATH_KEY);
		Path configPath = pathname != null ? Path.of(pathname) : null;
		*/
		return new StateProperties(mode, stackPath);
	}
	

	public Mode mode;
	
	public final Path stackPath;
	
	//public final Path configPath;
	
	/**
	 * 
	 * @param mode
	 * @param codeRoot
	 * @param dbRoot
	 */
	public StateProperties(Mode mode, Path stackPath) {
		super();
		this.mode = mode;
		this.stackPath = stackPath;
		//this.configPath = configPath;
	}
	
	
	public void print() {
		System.out.println("mode KEY = " + mode.key);
		System.out.println("> stack path: " + stackPath);
		//System.out.println("> config path: " + configPath);
	}
	
}
