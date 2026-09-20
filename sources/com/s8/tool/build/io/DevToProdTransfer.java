package com.s8.tool.build.io;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.EnumSet;

import com.s8.meta.env.environment.S8Env;
import com.s8.tool.build.CopyFileVisitor;
import com.s8.tool.build.cmd.S8CmdException;

public class DevToProdTransfer {

	public final Path devRootPath;


	public final Path prodRootPath;


	public DevToProdTransfer(String targetName) {
		super();
		this.devRootPath = S8Env.LOCAL.getDevRootPath().resolve(targetName);
		this.prodRootPath = S8Env.LOCAL.getProdRootPath().resolve(targetName);
	}

	/**
	 * 
	 * @param pathname
	 * @return
	 */
	public boolean isPresent(String pathname) {
		return Files.exists(devRootPath.resolve(pathname));
	}
	

	public void createDirectories(String... targetPathnames) throws IOException {
		for(String targetPathname : targetPathnames) {

			/* create path */
			Path target = prodRootPath.resolve(targetPathname);

			/* create directory if not yet created */
			Files.createDirectories(target);
		}
	}


	/**
	 * Delete all folder and files from root targetPathname
	 * @param targetPathname
	 * @param isVerbose
	 * @throws S8CmdException
	 * @throws IOException
	 */
	public void cleanUp(String targetPathname, boolean isVerbose) throws S8CmdException, IOException {

		/* path to the directory   */
		Path rootDirectoryPath = prodRootPath.resolve(targetPathname);

		if(Files.exists(rootDirectoryPath)) {
			Files.walk(rootDirectoryPath) /* Traverse the file tree in depth-first order */
			.sorted(Comparator.reverseOrder())
			.forEach(path -> {
				try {
					if(isVerbose) { System.out.println("Deleting: " + path); }

					/* delete each file or directory */
					Files.delete(path);
				} catch (IOException e) {
					if(isVerbose) {
						e.printStackTrace();	
					}
				}
			});	
		}
	}

	
	/**
	 * 
	 * @param pathname
	 * @throws IOException
	 */
	public void copyFile(String pathname) throws IOException {

		Path origin = devRootPath.resolve(pathname);
		if(!Files.exists(origin)) { throw new IOException("Missing origin file: "+pathname); }

		Path target = prodRootPath.resolve(pathname);

		Files.copy(origin, target, 
				StandardCopyOption.REPLACE_EXISTING, 
				StandardCopyOption.COPY_ATTRIBUTES);

	}

	
	/**
	 * 
	 * @param origin
	 * @param target
	 * @param maxDepth (default value should be 64)
	 * @throws IOException
	 */
	public void copyAll(String originPathname, String targetPathname, int maxDepth) throws IOException {
		Path origin = devRootPath.resolve(originPathname);
		if(!Files.exists(origin)) { throw new IOException("Missing origin file: "+originPathname); }

		Path target = prodRootPath.resolve(targetPathname);

		/* create directory if not yet created */
		Files.createDirectories(target);


		CopyFileVisitor copyVisitor = new CopyFileVisitor(origin, target);
		EnumSet<FileVisitOption> fileVisitOptions = EnumSet.of(FileVisitOption.FOLLOW_LINKS);
		Files.walkFileTree(origin, fileVisitOptions, maxDepth, copyVisitor);	
	}


}
