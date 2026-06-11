package com.s8.meta.build.server;

import java.io.IOException;

public enum Status {

	OK((byte) 0x20, "OK : Everything terminated successfully"),
	
	WARNING((byte) 0x32, "Warning : minor discurption while executing commands"),
	
	ERROR((byte) 0x42, "Error : failed to execute command. See attached message to get the details"),

	CLOSED((byte) 0x62, "CLOSED : Server is now closed");
	
	
	
	
	public final byte code;
	

	public final String message;


	private Status(byte code, String message) {
		this.code = code;
		this.message = message;
	}
	
	
	/**
	 * 
	 * @param code
	 * @return
	 * @throws IOException
	 */
	public static Status read(byte code) throws IOException {
		switch(code) {
		
		case 0x20 : return OK;
		case 0x32 : return WARNING;
		case 0x42 : return ERROR;
		case 0x62 : return CLOSED;
		
		default : throw new IOException("Unknown status code: " + code);
		}
	}
	
}
