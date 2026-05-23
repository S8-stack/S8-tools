package com.s8.meta.tests;

import java.io.IOException;
import java.nio.file.Path;

import com.s8.meta.build.io.FormattedFileWriter;

public class TestFileWriter {

	public static void main(String[] args) throws IOException {

		FormattedFileWriter fileWriter = new FormattedFileWriter(params -> {
			params.path = Path.of("outputs/file.txt");
			params.maxLineLength = 72;
		});
		
		fileWriter.append("To add a MANIFEST.MF file to a JAR file in Java, you need to create or modify the manifest file and include it when creating or updating the JAR. The MANIFEST.MF file, located in the META-INF directory of the JAR, contains metadata such as the main class, classpath, and other configurations. Below are the steps to add or update a manifest in a JAR, including manual methods and using build tools like Maven or Gradle.");
		fileWriter.close();
		

		FormattedFileWriter fileWriter2 = new FormattedFileWriter(params -> {
			params.path = Path.of("outputs/file2.txt");
			params.maxLineLength = 72;
		});
		
		fileWriter2.append("To add a MANIFEST.MF file to a JAR file in Java, you need to create or modify the mani\nfest file and include it when cr");
		fileWriter2.append("eating or updating the JAR. ");
		fileWriter2.append("The MANIFEST.MF\n file, located \nin the META-INF directory of the JAR, ");
		fileWriter2.append("contains metadata such as the main class, classpath, and other configurations. Below are the steps to add or update a manifest in a JAR, including manual methods and using build tools like Maven or Gradle.");
				
		fileWriter2.close();
	}

}
