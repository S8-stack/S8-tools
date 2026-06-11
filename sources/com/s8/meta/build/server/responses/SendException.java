package com.s8.meta.build.server.responses;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import com.s8.meta.build.server.Head;
import com.s8.meta.build.server.Status;
import com.s8.meta.build.server.Utf8String;

/**
 * 
 */
public class SendException extends Response {
	
	public final static byte CODE = 0x27;
	
	public final static byte MESSAGE_ELEMENT_CODE = 0x01;

	public final static byte STACK_TRACE_ELEMENT_CODE = 0x02;
	
	
	private final Status status;
	
	private final List<OutputElement> elements;
	
	private int bodyLength;
	
	
	public SendException(Status status, Exception exception){
		super();
		this.status = status;
		this.elements = new ArrayList<OutputElement>();
		
		this.elements.add(new OutputElement(1, exception.getMessage()));
		StackTraceElement[] stackTrace = exception.getStackTrace();
		int nElements = stackTrace.length;
		for(int i =0; i<nElements; i++) {
			this.elements.add(OutputElement.buildStackElement(stackTrace[i]));
		}
		
		bodyLength = 4;
		for(OutputElement element : elements) {
			bodyLength += 4 + element.getBytcount();
		}
	}
	


	@Override
	public Head onHeadSending() {
		return new Head(status, CODE, bodyLength);
	}


	@Override
	public ByteBuffer onBodySending() throws IOException {
		ByteBuffer buffer = ByteBuffer.allocate(bodyLength);
		buffer.putInt(elements.size());
		for(OutputElement element : elements) { element.write(buffer); }
		return buffer;
	}
	
	
	
	private static class OutputElement {
		
		public static OutputElement buildStackElement(StackTraceElement element) {
			String text = "in " + element.getClassName() + ", for method : " + element.getMethodName() + ", at line " + element.getLineNumber();
			return new OutputElement(2, text);
		}
		
		private final int type;
		
		private final Utf8String string;

		public OutputElement(int type, String text) {
			super();
			this.type = type;
			this.string = Utf8String.fromString(text);
		}
		
		public int getBytcount() {
			return 1 + string.getBytecount();
		}
		
		public void write(ByteBuffer buffer) {
			buffer.put((byte) type);
			string.write(buffer);
		}
		
		
	}
	
	
}
