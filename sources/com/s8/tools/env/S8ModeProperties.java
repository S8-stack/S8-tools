package com.s8.tools.env;

import java.nio.file.Path;
import java.util.Properties;


/**
 * 
 */
public class S8ModeProperties {
	
	public final static String STACK_PATH_KEY = ".stack";
	
	//public final static String CONFIG_PATH_KEY = ".config";
	
	
	public static S8ModeProperties parse(Properties properties, S8Mode mode) {
		
		String pathname;
		
		pathname = properties.getProperty(mode.key + STACK_PATH_KEY);
		Path stackPath = pathname != null ? Path.of(pathname) : null;
		
		/*
		pathname = properties.getProperty(mode.key + CONFIG_PATH_KEY);
		Path configPath = pathname != null ? Path.of(pathname) : null;
		*/
		return new S8ModeProperties(mode, stackPath);
	}
	

	public S8Mode mode;
	
	public final Path stackPath;
	
	//public final Path configPath;
	
	/**
	 * 
	 * @param mode
	 * @param codeRoot
	 * @param dbRoot
	 */
	public S8ModeProperties(S8Mode mode, Path stackPath) {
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
