package com.s8.meta.build.server.requests;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import com.s8.meta.build.server.responses.Response;
import com.s8.meta.build.server.responses.SendMessage;

public class EchoMessage extends Request {
	
	public final static byte CODE = (byte) 0x23;
	
	
	public EchoMessage(int bodyLength) {
		super(bodyLength);
	}

	
	@Override
	public Response onBodyReceived(ByteBuffer buffer) throws IOException {
		byte[] bytes = new byte[bodyLength];
		buffer.get(bytes);
		String str = new String(bytes, StandardCharsets.UTF_8);
		return new SendMessage(str);
	}

}
