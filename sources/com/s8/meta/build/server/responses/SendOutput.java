package com.s8.meta.build.server.responses;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.meta.build.server.Head;
import com.s8.meta.build.server.Status;
import com.s8.meta.build.server.Utf8String;

public class SendOutput extends Response {
	
	public final static byte CODE = 0x23;
	
	
	private final Status status;
	
	private final Utf8String string;
	
	
	public SendOutput(Status status, String text){
		super();
		this.status = status;
		this.string = Utf8String.fromString(text);
	}


	@Override
	public Head onHeadSending() {
		return new Head(status, CODE, string.getBytecount());
	}


	@Override
	public ByteBuffer onBodySending() throws IOException {
		ByteBuffer buffer = ByteBuffer.allocate(string.getBytecount());
		string.write(buffer);
		return buffer;
	}
	
}
