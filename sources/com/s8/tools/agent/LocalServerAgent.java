package com.s8.tools.agent;

import java.io.IOException;
import java.net.SocketException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Client of the local server agent.
 * <p>
 * {@link #requestShutdown()} sends {@code SHUTDOWN} on the agent socket and prints the reply,
 * the same exchange as {@code com.airgap.deployer.model.LocalAgent#requestShutdown}.
 * The socket path and token match {@code com.s8.core.web.xenon.agent.XeLocalAgent}.
 * A message is one unsigned length byte followed by that many UTF-8 bytes.
 */
public class LocalServerAgent {


	public static final String SERVER_SOCKET_PATH = "/tmp/agent-server.socket";

	public static final String SHUTDOWN_MESSAGE = "SHUTDOWN";


	/**
	 * @return true when the server was asked to stop, false when the socket could not be reached
	 */
	public boolean requestShutdown() {
		boolean connected = false;
		try (SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX)) {
			channel.connect(UnixDomainSocketAddress.of(Path.of(SERVER_SOCKET_PATH)));
			connected = true;
			System.out.println("Connected to server");

			sendMessage(channel, SHUTDOWN_MESSAGE);
			try {
				System.out.println(receiveMessage(channel));
			}
			catch (IOException exception) {
				exception.printStackTrace();
			}
			return true;
		}
		catch (SocketException exception) {
			System.out.println("Unix server terminated the connection, likely because instructed to shutdown");
			return connected;
		}
		catch (IOException exception) {
			System.err.println("Failed to send shutdown: " + exception.getMessage());
			exception.printStackTrace();
			return false;
		}
	}


	private static void sendMessage(SocketChannel channel, String message) throws IOException {
		byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
		if(bytes.length > 255) {
			bytes = "Response too long".getBytes(StandardCharsets.UTF_8);
		}

		ByteBuffer buffer = ByteBuffer.allocate(1 + bytes.length);
		buffer.put((byte) bytes.length);
		buffer.put(bytes);
		buffer.flip();
		writeFully(channel, buffer);
	}


	private static String receiveMessage(SocketChannel channel) throws IOException {
		ByteBuffer header = ByteBuffer.allocate(1);
		if(readFully(channel, header) < 1) {
			throw new IOException("Failed to read message length");
		}

		int length = header.get(0) & 0xFF;
		ByteBuffer body = ByteBuffer.allocate(length);
		if(readFully(channel, body) < length) {
			throw new IOException("Incomplete message received");
		}
		return new String(body.array(), StandardCharsets.UTF_8).trim();
	}


	private static int readFully(SocketChannel channel, ByteBuffer buffer) throws IOException {
		int total = 0;
		while(buffer.hasRemaining()) {
			int count = channel.read(buffer);
			if(count < 0) { return total; }
			total += count;
		}
		return total;
	}


	private static void writeFully(SocketChannel channel, ByteBuffer buffer) throws IOException {
		while(buffer.hasRemaining()) {
			channel.write(buffer);
		}
	}
}
