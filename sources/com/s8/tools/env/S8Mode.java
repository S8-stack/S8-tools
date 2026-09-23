package com.s8.tools.env;


import java.io.IOException;


public enum S8Mode {

	UNDEFINED("undefined", 0x22) {
		@Override
		public boolean isJar() {
			return false;
		}
	},
	
	DEV("dev", 0x32) {
		@Override
		public boolean isJar() {
			return false;
		}
	},
	
	
	PROD("prod", 0x64) {
		@Override
		public boolean isJar() {
			return true;
		}
	};

	public abstract boolean isJar();
	
	
	
	public final String key;
	
	public final int code;
	
	private S8Mode(String key, int code) {
		this.key = key;
		this.code = code;
	}
	
	
	
	/**
	 * 
	 * @param code
	 * @return
	 * @throws IOException
	 */
	public static S8Mode fromCode(int code) throws IOException {
		switch(code) {
		case 0x22 : return UNDEFINED;
		case 0x32 : return DEV;
		case 0x64 : return PROD;
		default : throw new IOException("Unsupported mode code : " + code);
		}
	}

	
	

	public static S8Mode parse(String prop) {
		switch(prop) {
		
		case "dev" :
		case "d" :
		case "Dev" :
		case "DEV" :
			return S8Mode.DEV;

		case "prod" :
		case "p" :
		case "Prod" :
		case "PROD" :
			return S8Mode.PROD;


		default :  return S8Mode.UNDEFINED;
		}

	}
}
