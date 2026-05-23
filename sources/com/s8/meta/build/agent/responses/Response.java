package com.s8.meta.build.agent.responses;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.meta.build.agent.Head;

public abstract class Response {
	
	public abstract Head onHeadSending();
	
	
	public abstract ByteBuffer onBodySending() throws IOException;

}
