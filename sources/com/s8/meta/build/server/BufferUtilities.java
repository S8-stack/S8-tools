package com.s8.meta.build.server;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class BufferUtilities {

	

	
	
	/**
	 * 
	 * @param buffer
	 * @return
	 */
	public static String readUTF8String(ByteBuffer buffer) {
		return new String(readBytes(buffer), StandardCharsets.UTF_8);
	}
	
	
	
	
	/**
	 * 
	 * @param buffer
	 * @return
	 */
	public static byte[] readBytes(ByteBuffer buffer) {
		int nBytes = buffer.getInt();
		byte[] bytes = new byte[nBytes];
		buffer.get(bytes);
		return bytes;
	}
	
	
	public static void writeUTF8String(String str, ByteBuffer buffer) {
		writeBytes(str.getBytes(StandardCharsets.UTF_8), buffer);
	}
	
	
	
	
	/**
	 * 
	 * @param buffer
	 * @return
	 */
	public static void writeBytes(byte[] bytes, ByteBuffer buffer) {
		int nBytes = bytes.length;
		buffer.putInt(nBytes);
		buffer.get(bytes);
	}

}
