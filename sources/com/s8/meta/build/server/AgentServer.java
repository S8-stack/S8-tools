package com.s8.meta.build.server;


import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.Iterator;


public class AgentServer {

	
	
	
	private final int port;
	
	private final boolean isVerbose;
	
	boolean isRunning = false;
	
	
	public AgentServer(int port, boolean isVerbose) {
		super();
		this.port = port;
		this.isVerbose = isVerbose;
	}
	
	
	public void run() throws IOException {
		
		Selector selector = Selector.open();
		ServerSocketChannel serverChannel = ServerSocketChannel.open();

		serverChannel.bind(new InetSocketAddress(port));
		serverChannel.configureBlocking(false);
		serverChannel.register(selector, SelectionKey.OP_ACCEPT);

		if(isVerbose) {
			System.out.println("[Agent Server] Server listening on port " + port);			
		}

		isRunning = true;

		while (isRunning) {
			selector.select();

			Iterator<SelectionKey> keyIterator = selector.selectedKeys().iterator();

			while (keyIterator.hasNext()) {
				SelectionKey key = keyIterator.next();
				keyIterator.remove();

				try {
					if (key.isAcceptable()) {
						SocketChannel clientSocket = ((ServerSocketChannel) key.channel()).accept();
						clientSocket.configureBlocking(false);
						
						// Register the CLIENT channel for reading (this creates a new key)
						/* start by reading only (server behavior) */
		                SelectionKey clientKey = clientSocket.register(selector, SelectionKey.OP_READ);
						
						if(isVerbose) {
							System.out.println("Client connected: " + clientSocket.getRemoteAddress());	
						}
						clientKey.attach(new Connection(clientKey, clientSocket));
					} 
					else if (key.isReadable()) {

						Connection connection = (Connection) key.attachment();						
						connection.read();
						
					} 
					else if (key.isWritable()) {
						Connection connection = (Connection) key.attachment();						
						connection.write();
					}
				} catch (IOException e) {
					System.out.println("Client error: " + e.getMessage());
					key.cancel();
					key.channel().close();
				}
			}
		}
		
		if(isVerbose) {
			System.out.println("[Agent Server] Server closing... ");			
		}
	}
	
	
	
	
}
