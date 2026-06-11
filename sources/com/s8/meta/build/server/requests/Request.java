package com.s8.meta.build.server.requests;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.meta.build.server.responses.Response;

public abstract class Request {


	public int bodyLength;
	
	
	public Request(int bodyLength) {
		super();
		this.bodyLength = bodyLength;
	}


	public abstract Response onBodyReceived(ByteBuffer buffer) throws IOException;
	
}
