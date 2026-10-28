package com.s8.tools.props;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Properties;

import com.s8.tools.S8BuildException;
import com.s8.tools.env.S8Env;

/**
 * 
 */
public class StackS8ModuleProperties {


	public final static String RELATIVE_FILENAME = "_module.properties";


	public final static String TARGET_KEY = "target";
	public final static String TARGET_COMMENT= "the {jar file / project directory } name (for pathname composition)";
					
	public final static String MODULE_JAVA_NAME_KEY = "module.java";
	public final static String MODULE_JAVA_NAME_COMMENT= "the JAVA name of the module";
	

	public final static String DEPENDENCIES_COMMENT = "dependencies (by directory / target name used by forge module-path)";
	public final static String DEPENDENCIES_KEY = "dependencies";

	public final static String AUTHOR_COMMENT = "Author of the package";
	public final static String AUTHOR_KEY = "git.author";

	public final static String GRADE_COMMENT = "The maturity of the package";
	public final static String GRADE_KEY = "grade";

	public final static String MAIN_CLASS_KEY = "main";
	public final static String MAIN_CLASS_COMMENT = "Main class to boot";

	public final static String MODULE_WEB_NAME = "module.web";
	public final static String MODULE_WEB_COMMENT = "The pathname of the module web sources";


	/*
	branch     : main
	  commit     : 423e491e78401a0d61cba4cdc07b018fdedda76a
	  short      : 423e491
	  describe   : 423e491-dirty
	  dirty      : true
	  origin     : https://omega0.tail2cbff4.ts.net/S8/S8-tools.git
	 */
	
	/**
	 * target name
	 */
	String targetName;

	/**
	 * module name
	 */
	String moduleJavaName;

	/**
	 * module name
	 */
	String moduleWebName;


	/**
	 * assets name
	 */
	String moduleAssetsName;

	/**
	 * target name
	 */
	String author;

	/**
	 * grade
	 */
	String grade;

	
	GitProperties git;
	


	/**
	 * target name
	 */
	String mainClass;



	/**
	 * dependencies
	 */
	String[] dependencies;



	/**
	 * 
	 * @param moduleName
	 * @param target
	 * @param directDependencies
	 */
	public StackS8ModuleProperties() {
		super();
	}


	public String getJavaName() {
		return moduleJavaName;
	}


	public String getWebName() {
		return moduleWebName;
	}


	public String getMainClass() {
		return mainClass;
	}


	public String getAuthor() {
		return author;
	}
	
	
	public GitProperties getGitProperties() {
		return git;
	}


	public String getModuleAssetsName() {
		return moduleAssetsName;
	}


	public String getTargetName() {
		return targetName;
	}


	public String[] getDependencies() {
		return dependencies;
	}


	public static StackS8ModuleProperties load(String targetName) throws S8BuildException, IOException {
		
		if(targetName == null) { throw new IOException("Missing target name: null arg"); }
		
		Path path = S8Env.LOCAL.getStackRootPath().resolve(targetName).resolve(RELATIVE_FILENAME);

		if(!Files.exists(path)) { return null; }

		String filename = path.toString();

		StackS8ModuleProperties config = new StackS8ModuleProperties();

		config.targetName = targetName;


		Properties properties = new Properties();

		if(!new File(filename).exists()) {
			throw new S8BuildException("Missing property file for target = "+targetName+" ("+filename+")");
		}

		assertPathCaseMatches(path);

		try (FileInputStream fileInputStream = new FileInputStream(filename)){


			properties.load(fileInputStream);

		} catch (IOException ex) {
			System.out.println(ex.getMessage());
		}
		
		String target = properties.getProperty(TARGET_KEY);
		if(!targetName.equals(target)) {
			throw new S8BuildException("target name decclared by this property files differs from arguement: illegal state");
		}

		String moduleJavaName = properties.getProperty(MODULE_JAVA_NAME_KEY);
		if(moduleJavaName != null) {
			moduleJavaName = moduleJavaName.trim();
		}
		else {
			throw new IOException("Build file is missing the ${module.java} property, for target = "+targetName);
		}
		config.moduleJavaName = moduleJavaName;
		

		String author = properties.getProperty(AUTHOR_KEY);
		config.author = author;
		
		String grade = properties.getProperty(GRADE_KEY);
		config.grade = grade;
		

		config.git = GitProperties.load(properties);

		String mainClass = properties.getProperty(MAIN_CLASS_KEY);
		config.mainClass = mainClass;


		String[] dependencies = new String[0];
		String dependenciesProperty = properties.getProperty(DEPENDENCIES_KEY);
		if(dependenciesProperty != null) {
			String[] array = dependenciesProperty.trim().split(" *, *");
			int nDependencies = array.length;
			dependencies = new String[nDependencies];
			for (int i = 0; i < nDependencies; i++) {
				dependencies[i] = array[i];
			}
		}
		config.dependencies = dependencies;
		/* else: just no dependencies */


		String moduleWebName = properties.getProperty(MODULE_WEB_NAME);
		if(moduleWebName != null) {
			moduleWebName = moduleWebName.trim();
		}
		else {
			moduleWebName = targetName;
		}
		config.moduleWebName = moduleWebName;


		/* module name */
		return config;			


	}


	@Override
	public String toString() {
		return "S8BuildConfiguration [\n" + "module name = " + moduleJavaName + ",\n" + "target name = " + targetName
				+ ",\n" + "dependencies = " + Arrays.toString(dependencies) + ']';
	}



	/**
	 * Main utility method: Checks if the given Path matches the real case on disk
	 * @throws S8BuildException 
	 * @throws IOException 
	 */
	public static void assertPathCaseMatches(Path givenPath) throws S8BuildException, IOException {
		if (!Files.exists(givenPath)) {
			throw new S8BuildException("File does not exist: " + givenPath);
		}

		Path realPath = givenPath.toRealPath();           // Resolves to actual case
		String givenStr = givenPath.toString();
		String realStr = realPath.toString();

		if (!givenStr.equals(realStr)) {
			throw new S8BuildException(String.format("""
					Case mismatch detected!
					Given path : %s
					Real path  : %s
					""", givenStr, realStr));
		}

		System.out.println("✓ Path case is correct: " + realStr);
	}

	
	
	public void save() throws IOException, S8BuildException {
		Path path = S8Env.LOCAL.getStackRootPath().resolve(targetName).resolve(RELATIVE_FILENAME);
		
		/* clear any previous version */
		Files.deleteIfExists(path);
		
		StringBuilder b = new StringBuilder();
		
		if(targetName == null) { throw new S8BuildException("target name cannot be null"); }
		appendProperty(b, TARGET_COMMENT, TARGET_KEY, targetName);
		
		if(moduleJavaName == null) { throw new S8BuildException("moduleJavaName name cannot be null"); }
		appendProperty(b, MODULE_JAVA_NAME_COMMENT, MODULE_JAVA_NAME_KEY, moduleJavaName);
		
		if(moduleWebName != null) {
			appendProperty(b, MODULE_WEB_COMMENT, MODULE_WEB_NAME, moduleWebName);			
		}
		
		
		if(author != null) { 
			appendProperty(b, AUTHOR_COMMENT, AUTHOR_KEY, author);
		}
		
		if(grade != null) { 
			appendProperty(b, GRADE_COMMENT, GRADE_KEY, grade);
		}
		
		git.save(b);
		
		if(mainClass != null) { 
			appendProperty(b, MAIN_CLASS_COMMENT, MAIN_CLASS_KEY, mainClass);
		}
		
		if(dependencies != null) {
			appendProperty(b, DEPENDENCIES_COMMENT, DEPENDENCIES_KEY, dependencies);
		}
		
		Files.writeString(path, b.toString(), StandardOpenOption.CREATE);
		
	}
	
	public static void appendProperty(StringBuilder builder, String comment, String key, String value) {
		if(value != null) {
			if(builder.length() > 0) { builder.append("\n"); }
			appendComment(builder, comment);
			builder.append(key); builder.append(" = "); builder.append(value); builder.append('\n');	
		}
	}
	
	public static void appendProperty(StringBuilder builder, String comment, String key, String[] values) {
		if(values != null && values.length > 0) {
			if(builder.length() > 0) { builder.append("\n"); }
			appendComment(builder, comment);
			builder.append(key); builder.append(" = "); builder.append(values[0]);
			if(values.length > 1) {
				for(int i = 1; i < values.length; i++) {
					builder.append(", \\\n\t");
					builder.append(values[i]);
				}	
			}
		}
	}

	
	public static void appendComment(StringBuilder builder, String text) {
		if(text != null) {
			builder.append("# "); builder.append(text); builder.append('\n');
		}
	}



	
}
