package com.s8.meta.build.io;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CoderResult;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedList;
import java.util.Queue;


/**
 * 
 */
public class FormattedFileWriter {

	public static class Params {
		public int bufferSize = 1024;
		public Charset charset = StandardCharsets.UTF_8;
		public Path path = null;
		public int maxLineLength = -1;

		public int continuationChar = -1;
	}

	public @FunctionalInterface interface Setup { public void apply(Params params); } 

	public final static int MAX_WRITE_OUTS = 8192;

	private int bufferSize;

	private FileChannel channel;

	private final CharsetEncoder encoder;

	private Queue<String> chunks;

	/**
	 * Left in WRITE mode
	 */
	private CharBuffer charBuffer;

	/**
	 * Left in READ mode
	 */
	private ByteBuffer byteBuffer;



	private int maxLineLength;

	private int lastLineLength;

	private String breakSequence;

	public FormattedFileWriter(Setup setup) throws IOException {
		super();

		Params params = new Params();
		setup.apply(params);

		Path path = params.path;

		// Ensure parent directories exist
		Files.createDirectories(path.getParent());

		/* create file if does not exist yet */
		channel = FileChannel.open(path, new OpenOption[]{  
				StandardOpenOption.CREATE,
				StandardOpenOption.WRITE
		});

		encoder = params.charset.newEncoder();

		bufferSize = params.bufferSize;

		byteBuffer = ByteBuffer.allocate(bufferSize);

		charBuffer = CharBuffer.allocate(bufferSize);

		chunks = new LinkedList<String>();

		maxLineLength = params.maxLineLength;

		lastLineLength = 0;
		
		breakSequence = params.continuationChar >= 0 ? new String(new char[] { '\n', (char) params.continuationChar }) : "\n";
	}



	public void append(String str) throws IOException {

		String current = str;

		while(current != null && current.length() > 0) {
			if(maxLineLength > 0) {
				int remainingLength = maxLineLength - lastLineLength;
				int index = current.indexOf('\n');
				if(index >= 0) {
					if(index <= remainingLength) {
						chunks.add(current.substring(0, index + 1));
						current = current.substring(index + 1); /* terminate here */
					}
					else {
						chunks.add(current.substring(0, remainingLength).concat(breakSequence));
						current = current.substring(remainingLength);
					}
					lastLineLength = 0;
				}
				else {
					int length = current.length();
					if(length <= remainingLength) {
						chunks.add(current);
						lastLineLength += length;
						current = null; /* terminate here */
					}
					else {
						chunks.add(current.substring(0, remainingLength).concat(breakSequence));
						lastLineLength = 0;
						current = current.substring(remainingLength);
					}
				}
			}	
		}

		flushChunks();
	}


	private void flushChunks() throws IOException {
		while(!chunks.isEmpty()) {

			String str = chunks.poll();

			int l = str.length();

			if(l > bufferSize) {
				throw new IOException("String length exceed buffer size");
			}


			if(l > charBuffer.remaining()) {

				flushCharBuffer();

				if(l > charBuffer.remaining()) { throw new IOException("Fialed to write: overflow"); }
			}

			charBuffer.put(str);
		}
	}

	public void close() throws IOException {

		flushCharBuffer();

		flushByteBuffer();

		channel.close();
	}


	private void flushCharBuffer() throws IOException {
		int count = 0;
		while(charBuffer.position() > 0 && count < MAX_WRITE_OUTS) {

			charBuffer.flip();

			// no end of file
			CoderResult result = encoder.encode(charBuffer, byteBuffer, false);

			/*
			 *	Note that we only try a single push since the expensive operation is 
			 * the channel write 
			 */
			if(result.isOverflow()) {

				// switch to read mode (prepare for channel writing)
				byteBuffer.flip();

				// write
				channel.write(byteBuffer);

				byteBuffer.compact();
			}

			charBuffer.compact();

			count++;
		}
	}

	private void flushByteBuffer() throws IOException {
		int count = 0;
		while(byteBuffer.position() > 0 && count < MAX_WRITE_OUTS) {
			// switch to read mode (prepare for channel writing)
			byteBuffer.flip();

			// write
			channel.write(byteBuffer);

			byteBuffer.compact();

			count++;
		}
	}



}
