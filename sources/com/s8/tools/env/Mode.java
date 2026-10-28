package com.s8.tools.env;


import java.io.IOException;


public enum Mode {

	UNDEFINED("undefined", 0x22) {
		@Override
		public boolean isJar() {
			return false;
		}
	},
	
	CODEBASE("codebase", 0x32) {
		@Override
		public boolean isJar() {
			return false;
		}
	},
	
	
	STACK("stack", 0x64) {
		@Override
		public boolean isJar() {
			return true;
		}
	};

	public abstract boolean isJar();
	
	
	
	public final String key;
	
	public final int code;
	
	private Mode(String key, int code) {
		this.key = key;
		this.code = code;
	}
	
	
	
	/**
	 * 
	 * @param code
	 * @return
	 * @throws IOException
	 */
	public static Mode fromCode(int code) throws IOException {
		switch(code) {
		case 0x22 : return UNDEFINED;
		case 0x32 : return CODEBASE;
		case 0x64 : return STACK;
		default : throw new IOException("Unsupported mode code : " + code);
		}
	}

	
	

	public static Mode parse(String prop) {
		switch(prop) {
		
		case "dev", "d", "Dev", "DEV" :
		case "code", "codeabse", "CODE", "CODEBASE" :
			return Mode.CODEBASE;

		case "prod", "p", "Prod", "PROD" :
		case "STACK", "stack" :
			return Mode.STACK;

		default :  return Mode.UNDEFINED;
		}

	}
}
