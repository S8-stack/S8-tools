package com.s8.meta.build.server;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;


/**
 * 
 */
public class Utf8String {
	
	public static Utf8String fromString(String str) {
		return new Utf8String(str.getBytes(StandardCharsets.UTF_8));
	}

	
	public static Utf8String read(ByteBuffer buffer) {
		int length = buffer.getInt();
		byte[] bytes = new byte[length];
		buffer.get(bytes);
		return new Utf8String(bytes);
	}
	
	
	private final byte[] bytes;

	public Utf8String(byte[] bytes) {
		super();
		this.bytes = bytes;
	}

	public int getBytecount() {
		return bytes.length + 4;
	}
	
	@Override
	public String toString() {
		return new String(bytes, StandardCharsets.UTF_8);
	}
	
	
	public void write(ByteBuffer buffer) {
		buffer.putInt(bytes.length);
		buffer.put(bytes);
	}
	
	
}
