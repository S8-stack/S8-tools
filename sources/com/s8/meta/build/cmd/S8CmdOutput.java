package com.s8.meta.build.cmd;

public class S8CmdOutput {
	
	public final int exitValue;
	public final String inputMessage;
	public final String errorMessage;

	public S8CmdOutput(int exitValue, String inputMessage, String errorMessage) {
		super();
		this.exitValue = exitValue;
		this.inputMessage = inputMessage;
		this.errorMessage = errorMessage;
	}

	public void print(String name) {
		if(exitValue == 0) {
			System.out.println(name + " successful : (exit code = "+exitValue+")");
			if(inputMessage != null) { System.out.println(inputMessage); }
			if(errorMessage != null) { System.out.println(errorMessage); }
		}
		else {
			System.out.println(name + " failed : (exit code = "+exitValue+")");
			if(inputMessage != null) { System.out.println(inputMessage); }
			if(errorMessage != null) { System.err.println(errorMessage); }	
		}
	}

}
