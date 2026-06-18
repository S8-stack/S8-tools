package com.s8.meta.build.props;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Properties;

import com.s8.meta.build.S8BuildException;
import com.s8.meta.env.environment.S8Env;
import com.s8.meta.env.environment.S8Mode;

/**
 * 
 */
public class S8ModuleBuildProps {


	public final static String RELATIVE_FILENAME = "build.properties";


	public final static String MODULE_JAVA_NAME_KEY = "module.java";

	//public final static String TARGET_KEY = "target";

	public final static String DEPENDENCIES_KEY = "dependencies";

	public final static String AUTHOR_KEY = "author";

	public final static String MAIN_CLASS_KEY = "main";

	public final static String MODULE_WEB_NAME = "module.web";



	/**
	 * target name
	 */
	private String targetName;

	/**
	 * module name
	 */
	private String moduleJavaName;

	/**
	 * module name
	 */
	private String moduleWebName;


	/**
	 * assets name
	 */
	private String moduleAssetsName;

	/**
	 * target name
	 */
	private String author;

	/**
	 * target name
	 */
	private String mainClass;



	/**
	 * dependencies
	 */
	private String[] dependencies;

	/**
	 * 
	 * @param moduleName
	 * @param target
	 * @param directDependencies
	 */
	public S8ModuleBuildProps() {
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


	public String getModuleAssetsName() {
		return moduleAssetsName;
	}


	public String getTargetName() {
		return targetName;
	}


	public String[] getDependencies() {
		return dependencies;
	}


	public static S8ModuleBuildProps load(S8Mode mode, String targetName) throws S8BuildException, IOException {


		Path path = S8Env.LOCAL.getRootPath(mode).resolve(targetName).resolve(RELATIVE_FILENAME);




		String filename = path.toString();

		S8ModuleBuildProps config = new S8ModuleBuildProps();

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

}
