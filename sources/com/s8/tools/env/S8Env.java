package com.s8.tools.env;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;



/**
 * All fields effectively finals, so synchronized initialize method enable full sync
 */
public class S8Env {

	public final static String CONF_PATHNAME = "/etc/s8-conf.properties";
	
	//public final static String NODE_ID = "node.id";
	
	public final static String JAVA_HOME_KEY = "JAVA_HOME";
	
	public final static String MODE_KEY = "mode";
	

	public final static String LOG_PATHNAME_KEY = "mode";
	

	public final static S8Env LOCAL = new S8Env();


	private boolean isInitialized = false;
	
	
	private String javaHome;
	
	private String logPathname;


	private StateProperties[] states;



	private S8Env() {
	}


	
	/**
	 * 
	 */
	private synchronized void initialize() {
		if(!isInitialized) {
			

			Properties properties = new Properties();
			FileInputStream fileInputStream = null;
			try {

				fileInputStream = new FileInputStream(CONF_PATHNAME);
				properties.load(fileInputStream);

			} catch (IOException ex) {
				System.out.println(ex.getMessage());
			} finally {
				if (fileInputStream != null) {
					try {
						fileInputStream.close();
					} catch (IOException e) {
						e.printStackTrace();
					}
				}
			}

			//this.nodeId = properties.getProperty(NODE_ID);
			
			this.javaHome = properties.getProperty(JAVA_HOME_KEY);
			
			
			this.logPathname = properties.getProperty(LOG_PATHNAME_KEY);
			
			
			states = new StateProperties[Mode.values().length];

			for(Mode state : Mode.values()) {
				states[state.ordinal()] = StateProperties.parse(properties, state);
			}

			isInitialized = true;
		}
	}




	
	
	/**
	 * 
	 * @return the JAVA_HOME parameter
	 */
	/*
	public String getJavaHome() {
		initialize();
		return javaHome;
	}
	*/
	
	
	public String getLogPathname() {
		initialize();
		return logPathname;
	}
	

	public StateProperties getModeProperties(Mode mode) {
		initialize();
		return states[mode.ordinal()];
	}

	
	
	public Path getRootPath(Mode mode) throws IOException {
		Path path = getModeProperties(mode).stackPath;
		if(path == null) { 
			throw new IOException("[S8Env] root path is undefined for mode : "+mode);
		}
		return path;
	}
	
	
	public Path getCodebaseRootPath() {
		initialize();
		return getModeProperties(Mode.CODEBASE).stackPath;
	}
	
	public Path getStackRootPath() {
		initialize();
		return getModeProperties(Mode.STACK).stackPath;
	}
	


	public void print() {
		initialize();
		System.out.println("JAVA_HOME: " + javaHome);
		getModeProperties(Mode.CODEBASE).print();
		getModeProperties(Mode.STACK).print();
	}
	
}
