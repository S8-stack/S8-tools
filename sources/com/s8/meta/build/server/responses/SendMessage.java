package com.s8.meta.build.server.responses;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import com.s8.meta.build.server.Head;
import com.s8.meta.build.server.Status;

public class SendMessage extends Response {
	
	public final static byte CODE = 0x22;
	
	
	public final static int CAPACITY = 256;
	
	
	public final byte[] bytes;
	
	
	public SendMessage(String text){
		this.bytes = text.getBytes(StandardCharsets.UTF_8);
		
	}
	

	@Override
	public Head onHeadSending() {
		return new Head(Status.OK, CODE, bytes.length);
	}


	@Override
	public ByteBuffer onBodySending() throws IOException {
		ByteBuffer buffer = ByteBuffer.allocate(bytes.length);
		buffer.put(bytes);
		return buffer;
	}

}
