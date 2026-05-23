package com.s8.meta.build;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.s8.meta.build.io.FormattedFileWriter;
import com.s8.meta.env.environment.S8Mode;

/**
 * Targer is to generate:
 * 
 * Manifest-Version: 1.0
Created-By: 1.8.0_281 (Oracle Corporation)
Main-Class: com.example.Main
Class-Path: lib/dependency1.jar lib/dependency2.jar
 * 
 */
class MetaInf {

	public final static int MAX_LINE_LENGTH = 72;

	public int version = 1;

	public int subVersion = 0;

	public String author = "1.8.0_281 (AlphaVentor)";

	public String mainClass = null;

	public List<String> dependencies = new ArrayList<>();

	public MetaInf() {

	}


	public void generate(Path path) throws IOException {

		FormattedFileWriter fileWriter = new FormattedFileWriter(params -> { 
			params.bufferSize = 1024;
			params.charset = StandardCharsets.UTF_8;
			params.maxLineLength = MAX_LINE_LENGTH;
			params.path = path;
			params.continuationChar = ' ';
		});


		fileWriter.append("Manifest-Version: " + version + '.' + subVersion + '\n');

		if(author != null) {
			fileWriter.append("Created-By: " + author + '\n');	
		}

		if(mainClass != null) {
			fileWriter.append("Main-Class: " + mainClass + '\n');	
		}
		
		/* specify build mode */
		fileWriter.append("Build-Mode: " + S8Mode.PROD.key + '\n');	
		
		if(dependencies.size() > 0) {
			int n = dependencies.size();
			StringBuilder classPathBuilder = new StringBuilder();
			for(int i = 0; i<n; i++) {
				if(i>0) { classPathBuilder.append(' '); }
				classPathBuilder.append(dependencies.get(i));
			}
			classPathBuilder.append('\n');
			fileWriter.append("Class-Path: " + classPathBuilder.toString());	
		}

		fileWriter.close();
	}

}
