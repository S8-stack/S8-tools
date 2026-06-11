package com.s8.meta.build.server;


import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

public class RunAgentServer {

	private static final int PORT = 3000;
	private static final String RESPONSE = "Hello from NIO Server!\n";

	public static void main(String[] args) throws IOException {
		
		Selector selector = Selector.open();
		ServerSocketChannel serverChannel = ServerSocketChannel.open();

		serverChannel.bind(new InetSocketAddress(PORT));
		serverChannel.configureBlocking(false);
		serverChannel.register(selector, SelectionKey.OP_ACCEPT);

		System.out.println("NIO Server listening on port " + PORT);

		ByteBuffer readBuffer = ByteBuffer.allocate(1024);

		while (true) {
			selector.select();

			Iterator<SelectionKey> keyIterator = selector.selectedKeys().iterator();

			while (keyIterator.hasNext()) {
				SelectionKey key = keyIterator.next();
				keyIterator.remove();

				try {
					if (key.isAcceptable()) {
						SocketChannel client = ((ServerSocketChannel) key.channel()).accept();
						client.configureBlocking(false);
						client.register(selector, SelectionKey.OP_READ);
						System.out.println("Client connected: " + client.getRemoteAddress());
					} 
					else if (key.isReadable()) {
						SocketChannel client = (SocketChannel) key.channel();
						readBuffer.clear();
						int bytesRead = client.read(readBuffer);

						if (bytesRead > 0) {
							readBuffer.flip();
							String message = StandardCharsets.UTF_8.decode(readBuffer).toString().trim();
							System.out.println("Received: " + message);

							// Prepare response and switch to WRITE
							ByteBuffer writeBuffer = ByteBuffer.wrap(RESPONSE.getBytes(StandardCharsets.UTF_8));
							key.attach(writeBuffer);                    // Attach buffer to key
							key.interestOps(SelectionKey.OP_WRITE);     // Register for writing
						} else if (bytesRead == -1) {
							System.out.println("Client disconnected");
							client.close();
						}
					} 
					else if (key.isWritable()) {
						SocketChannel client = (SocketChannel) key.channel();
						ByteBuffer writeBuffer = (ByteBuffer) key.attachment();

						if (writeBuffer != null) {
							client.write(writeBuffer);

							if (!writeBuffer.hasRemaining()) {
								// Response fully sent
								System.out.println("Sent response to client");
								key.interestOps(SelectionKey.OP_READ);  // Back to reading
								key.attach(null);                       // Clean up
							}
						}
					}
				} catch (IOException e) {
					System.out.println("Client error: " + e.getMessage());
					key.cancel();
					key.channel().close();
				}
			}
		}
	}
}
