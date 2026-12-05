package com.s8.tools.env;

import java.nio.file.Path;
import java.util.Properties;

public class LogProperties {


	public final static String DERFAULT_PATHNAME = "~/logs";
	
	public final static String LOG_KEY = "log";
	
	public final static String PATHNAME_KEY = "path";
	
	

	public static LogProperties parse(Properties properties) {
		
		String pathname;
		
		pathname = properties.getProperty(LOG_KEY + '.' + PATHNAME_KEY);
		if (pathname == null || pathname.isBlank()) { pathname = DERFAULT_PATHNAME; }
		Path path = toPath(pathname.strip());
		
		/*
		pathname = properties.getProperty(mode.key + CONFIG_PATH_KEY);
		Path configPath = pathname != null ? Path.of(pathname) : null;
		*/
		return new LogProperties(path);
	}
	

	
	/**
	 * Java does not expand <code>~</code>: done here, so that <code>~/logs</code>
	 * means the user's home folder (and not a folder named "~" in the working directory).
	 */
	private static Path toPath(String pathname) {
		if (pathname.equals("~")) {
			return Path.of(System.getProperty("user.home"));
		}
		if (pathname.startsWith("~/")) {
			return Path.of(System.getProperty("user.home"), pathname.substring(2));
		}
		return Path.of(pathname);
	}


	public final Path path;
	
	//public final Path configPath;
	
	/**
	 * 
	 * @param mode
	 * @param codeRoot
	 * @param dbRoot
	 */
	public LogProperties(Path path) {
		super();
		this.path = path;
		//this.configPath = configPath;
	}
	
	
	public Path getPath() {
		return path;
	}
	
	
	public void print() {
		System.out.println("<log>");
		System.out.println("\tpath: " + path);
		System.out.println("</log>");
	}
}
