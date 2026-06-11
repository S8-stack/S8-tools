package com.s8.meta.build.server;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;

import com.s8.meta.build.server.requests.EchoMessage;
import com.s8.meta.build.server.requests.LoadFiles;
import com.s8.meta.build.server.requests.Request;
import com.s8.meta.build.server.responses.Response;


/**
 * 
 */
public class Connection {
	
	public final SelectionKey key;
	
	public final SocketChannel socket;
	
	private Mode mode;
	
	/** current request */
	private Request request;
	
	
	/**
	 * current response
	 */
	private Response response;
	
	private ByteBuffer readBuffer = null;
	
	private ByteBuffer writeBuffer = null;
	
	public Connection(SelectionKey key ,SocketChannel socket) {
		super();
		this.key = key;
		this.socket = socket;
		
		mode = Mode.RECEIVE_HEAD;
		readBuffer =  ByteBuffer.allocate(Head.HEAD_LENGTH);
		key.interestOps(SelectionKey.OP_READ);     // Register for reading
		
	}
	

	
	
	public void read() throws IOException {
		if(mode.isReading()) {
			
			int bytesRead = socket.read(readBuffer);
			
			if (bytesRead > 0 && !readBuffer.hasRemaining()) {
				readBuffer.flip();
				
				if(mode == Mode.RECEIVE_HEAD) {
					request = readRequest(readBuffer);
					
					mode = Mode.RECEIVE_BODY;
					readBuffer =  ByteBuffer.allocate(request.bodyLength);
					key.interestOps(SelectionKey.OP_READ);     // Register for reading
					
				}
				else if(mode == Mode.RECEIVE_BODY) {
					
					response = request.onBodyReceived(readBuffer);
					
					mode = Mode.SEND_HEAD;
					writeBuffer = response.onHeadSending().write();
					writeBuffer.flip();
					key.interestOps(SelectionKey.OP_WRITE);     // Register for writing
				}

			} else if (bytesRead == -1) {
				System.out.println("Client disconnected");
				socket.close();
			}
		}
	}
	
	

	public void write() throws IOException {
		if(mode.isWriting()) {
			
			int nBytesWritten = socket.write(writeBuffer);
			
			if (nBytesWritten > 0 && !writeBuffer.hasRemaining()) {
				
				if(mode == Mode.SEND_HEAD) {
					
					mode = Mode.SEND_BODY;
					writeBuffer = response.onBodySending();
					writeBuffer.flip();
					key.interestOps(SelectionKey.OP_WRITE);     // Register for writing
					
				}
				else if(mode == Mode.SEND_BODY) {
					
					mode = Mode.RECEIVE_HEAD;
					readBuffer = ByteBuffer.allocate(Head.HEAD_LENGTH);
					key.interestOps(SelectionKey.OP_READ);     // Register for writing
				}

			} else if (nBytesWritten == -1) {
				System.out.println("Client disconnected");
				socket.close();
			}
		}
	}
	
	
	public static Request readRequest(ByteBuffer buffer) throws IOException {
		
		Head head = Head.read(buffer);
		
		/*
		int properties = readBuffer.get();
		if(properties == 1) { System.out.print("hello"); }
		*/
		int code = head.bodyType;
		int bodyLength = head.bodyLength;
		switch(code) {
		
		case EchoMessage.CODE : return new EchoMessage(bodyLength);
		case LoadFiles.CODE : return new LoadFiles(bodyLength);
		
		default : throw new IOException("Unknown request code : 0x"+ Integer.toHexString(code));
		
		}
	}
	
}
