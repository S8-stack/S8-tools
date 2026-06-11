package com.s8.meta.build.server.requests;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;

import com.s8.meta.build.server.BufferUtilities;
import com.s8.meta.build.server.Status;
import com.s8.meta.build.server.responses.Response;
import com.s8.meta.build.server.responses.SendException;
import com.s8.meta.build.server.responses.SendOutput;

/**
 * 
 */
public class LoadFiles extends Request {


	public final static byte CODE = 0x32;

	public final static byte BYTE_MASK0 = 0b00000001;

	public final static byte FILE_HEADER = 0x64;


	public LoadFiles(int bytecount) {
		super(bytecount);
	}



	@Override
	public Response onBodyReceived(ByteBuffer buffer) {

		int properties = buffer.get();


		String rootPathname = BufferUtilities.readUTF8String(buffer);
		Path rootPath = Path.of(rootPathname);


		/* clear content */
		if((properties & BYTE_MASK0) != 0) {
			try {
				clearFolderContent(rootPath);
			}
			catch(IOException e) {
				return new SendException(Status.ERROR, e);
			}
		}


		/* write files */
		try {
			int nFiles = buffer.getInt();

			for(int iFile = 0; iFile < nFiles; iFile++) {
				if(buffer.get() != FILE_HEADER) { throw new IOException("Error in format"); }
				String relativePathname = BufferUtilities.readUTF8String(buffer);
				Path path = rootPath.resolve(relativePathname);
				byte[] file = BufferUtilities.readBytes(buffer);
				writeFileToDisk(path, file);
			}

			return new SendOutput(Status.OK, "All files copied");
		}
		catch(IOException e) {
			return new SendException(Status.ERROR, e);
		}
	}



	public static void writeFileToDisk(Path path, byte[] data) {

		try {
			// Create parent directories if they don't exist
			if (path.getParent() != null) {
				Files.createDirectories(path.getParent());
			}

			// Write the byte array to file
			Files.write(path, data, 
					StandardOpenOption.CREATE,           // Create file if not exists
					StandardOpenOption.TRUNCATE_EXISTING // Overwrite if exists
					);


		} catch (IOException e) {
			e.printStackTrace();
		}
	}


	/**
	 * 
	 * @param directoryPath
	 * @throws IOException
	 */
	public static void clearFolderContent(Path directoryPath) throws IOException {
		if (!Files.exists(directoryPath)) {
			return; // or throw exception
		}

		try (var walk = Files.walk(directoryPath)) {
			walk
			.sorted(Comparator.reverseOrder())   // important: delete files before directories
			.filter(path -> !path.equals(directoryPath)) // don't delete the root itself
			.forEach(path -> {
				try {
					Files.delete(path);
				} catch (IOException e) {
					System.err.println("Failed to delete: " + path + " - " + e.getMessage());
				}
			});
		}


	}

}
