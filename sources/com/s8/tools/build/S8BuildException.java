package com.s8.tools.build;

/**
 * 
 */
public class S8BuildException extends Exception {

	
	public static S8BuildException compose(String origin, S8BuildException exception) {
		return new S8BuildException(origin + " : " + exception.getMessage());
	}
	
	
	private static final long serialVersionUID = 1144943935757112183L;

	public S8BuildException(String message) {
		super(message);
	}

}
