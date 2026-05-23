package com.s8.meta.build.env;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;


/**
 * All fields effectively finals, so synchronized initialize method enable full sync
 */
public class S8BuildEnvironment {

	private final static String CONF_PATHNAME = "/etc/s8-conf.properties";
	
	//public final static String NODE_ID = "node.id";
	
	private final static String JAVA_HOME_KEY = "JAVA_HOME";
	

	public final static S8BuildEnvironment LOCAL = new S8BuildEnvironment();


	private boolean isInitialized = false;
	
	
	private String javaHome;


	private S8BuildEnvironment() {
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
			
			
			isInitialized = true;
		}
	}




	
	
	/**
	 * 
	 * @return the JAVA_HOME parameter
	 */
	public String getJavaHome() {
		initialize();
		return javaHome;
	}
	
	


	public void print() {
		initialize();
		System.out.println("JAVA_HOME: " + javaHome);
	}
	
}
