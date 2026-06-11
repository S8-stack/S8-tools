package com.s8.meta.build.server;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class Head {


	

	public static final byte[] TAG = "head".getBytes(StandardCharsets.UTF_8);
	
	/**
	 * Head: tag (4 bytes) + status code (1 byte) + payload type (1 byte) + payload length (4 bytes)
	 */
	public static final int HEAD_LENGTH = 10;
	
	
	public static final int RESPONSE_HEAD_LENGTH = 64;
	
	
	/**
	 * 
	 * @param buffer
	 * @return
	 * @throws IOException
	 */
	public static Head read(ByteBuffer buffer) throws IOException {
		
		/* tag */
		byte[] tag = new byte[4];
		buffer.get(tag);
		for(int i = 0; i<4; i++) { if(tag[i] != TAG[i]) { throw new IOException("Head is not matching preliminary tag"); } }
		
		Status status = Status.read(buffer.get());
		
		int bodyType = buffer.get();
		
		int bodyLength = buffer.getInt();
		
		return new Head(status, bodyType, bodyLength);
	}
	
	public final Status status;
	
	public final int bodyType;

	public final int bodyLength;

	public Head(Status status, int bodyType, int bodyLength) {
		super();
		this.status = status;
		this.bodyType = bodyType;
		this.bodyLength = bodyLength;
	}
	
	
	public ByteBuffer write() {
		ByteBuffer buffer = ByteBuffer.allocate(HEAD_LENGTH);
		buffer.put(TAG);
		buffer.put(status.code);
		buffer.put((byte) bodyType);
		buffer.putInt(bodyLength);
		return buffer;
	}
	
	
	
}
