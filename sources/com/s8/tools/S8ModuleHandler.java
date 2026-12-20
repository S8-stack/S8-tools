package com.s8.tools;

import java.io.IOException;
import java.nio.file.Path;

import com.s8.tools.classpath.ClassPathGen;
import com.s8.tools.cmd.S8CmdException;
import com.s8.tools.cmd.S8CmdOutput;
import com.s8.tools.cmd.S8CommandLauncher;
import com.s8.tools.env.S8BuildEnvironment;
import com.s8.tools.env.S8Env;
import com.s8.tools.exec.ExecGenerator;
import com.s8.tools.git.LocalGitInfo;
import com.s8.tools.io.DevToProdTransfer;
import com.s8.tools.props.CodebaseS8ModuleProperties;
import com.s8.tools.props.StackS8ModuleProperties;

/**
 * 
 */
public class S8ModuleHandler {

	public final static String ROOT_BUILD_DIR = "forge";

	public final static String SOURCES_PATH = "forge/java";

	public final static String CLASSES_PATH = "forge/classes";

	public final static String JAR_EXTENSION = ".jar";

	public final static String REPO_SOURCES_PATHNAME = "sources";
	public final static String REPO_WEBSOURCES_PATHNAME = "web-sources";
	public final static String REPO_ASSETS_PATHNAME = "static-assets";

	public final static String STACK_CLASSES_PATHNAME = "classes";
	public final static String STACK_WEBCLASSES_PATHNAME = "web-classes";
	public final static String STACK_ASSETS_PATHNAME = "static-assets";






	public static S8ModuleHandler load(S8BuildContext context, String targetName, String initiator) throws S8BuildException, IOException {

		/* determine if building module is required */
		CodebaseS8ModuleProperties buildProperties = CodebaseS8ModuleProperties.load(targetName);


		StackS8ModuleProperties builtProperties = StackS8ModuleProperties.load(targetName);




		if(buildProperties == null && builtProperties == null) { 
			throw new S8BuildException("Unbuildable module, no sources nor classes : "+targetName+ 
					".\n This module was required by " + initiator); 
		}

		if(buildProperties == null) { throw new S8BuildException("Missing dependency : "+targetName+ "(initiator: " + initiator +")"); }

		if (buildProperties.getTargetName() == null) {
			throw new S8BuildException("[S8ModuleBuilder] config declared module name MUST be non-null.");
		}

		if (!buildProperties.getTargetName().equals(targetName)) {
			throw new S8BuildException("[S8ModuleBuilder] config declared module name (" + buildProperties.getTargetName()
			+ ") is conflicting with " + "prompted name (" + targetName + ").");
		}

		System.out.println(targetName + " module : config file loaded");
		
		Path path = S8Env.LOCAL.getCodebaseRootPath().resolve(targetName);
		LocalGitInfo gitInfo = LocalGitInfo.read(path);

		S8ModuleHandler moduleHandler = new S8ModuleHandler(context, gitInfo, buildProperties, builtProperties);
		moduleHandler.initiator = initiator;
		return moduleHandler;
	}


	public final S8BuildContext context;

	public String initiator;

	
	/** the qualified name of the module */
	public final String targetName;
	

	
	/**
	 * The java module name
	 */
	public final String javaName;


	private LocalGitInfo gitInfo;
	/**
	 * buildProperties == null : 
	 */
	private CodebaseS8ModuleProperties codebaseProperties;

	private StackS8ModuleProperties stackProperties;


	public final S8ModuleDependencies dependencies;

	public final ExecGenerator bashGen;

	public final  ClassPathGen classPathGen;

	
	public boolean hasBeenFreshlyBuilt = false;


	/**
	 * 
	 * 
	 * @param JAVA_home
	 * @param cmdPathname
	 * @throws S8BuildException
	 * @throws IOException 
	 */
	public S8ModuleHandler(S8BuildContext context, LocalGitInfo gitInfo,
			CodebaseS8ModuleProperties codebaseProperties, StackS8ModuleProperties stackProperties) throws S8BuildException, IOException {
		super();

		this.context = context;
		if(codebaseProperties != null) {
			this.targetName = codebaseProperties.getTargetName();
			this.javaName = codebaseProperties.getJavaName();	
		}
		else {
			this.targetName = stackProperties.getTargetName();
			this.javaName = stackProperties.getJavaName();
		}
		this.gitInfo = gitInfo;
		this.codebaseProperties = codebaseProperties;
		this.stackProperties = stackProperties;

		dependencies = new S8ModuleDependencies(context, this);

		classPathGen = new ClassPathGen(this);

		bashGen = new ExecGenerator(this);
	}
	
	
	
	public static String getJarName(String targetName) {
		int i = targetName.lastIndexOf('/');
		return ((i >= 0) ? targetName.substring(i + 1) : targetName) + JAR_EXTENSION;
	}
	
	public String getJarName() {
		return getJarName(targetName);
	}
	
	public String getFolderName() {
		return targetName;
	}
	
	


	public boolean hasDevSources() {
		return codebaseProperties != null;
	}

	public boolean hasProdClasses() {
		return stackProperties != null;
	}

	public String[] getDirectDependencies() {
		if(codebaseProperties != null) {
			return codebaseProperties.getDependencies();
		}
		else {
			return stackProperties.getDependencies();
		}
	}



	public boolean isBuildable() throws S8BuildException, IOException {
		return hasDevSources() && dependencies.areValid();
	}
	
	
	public boolean isBuildUpToDate(boolean isVerbose) {
		if(isVerbose) { System.out.print("> " + targetName + " isBuildUpToDate ? "); }
	
		if(stackProperties == null) {
			if(isVerbose) { System.out.println("no : stackProperties == null"); }
			return false;
		}
		else if(!stackProperties.getGitProperties().isMatching(gitInfo, true)) {
			return false;
		}
		else if(!hasBeenFreshlyBuilt && gitInfo.isDirty()) {
			if(isVerbose) { System.out.println("no : !hasBeenFreshlyBuilt && gitInfo.isDirty()"); }
			return false;
		}
		else {
			if(isVerbose) { System.out.println("yes"); }
			return true;
		}
	}


	/**
	 * 
	 * @return module prod path
	 */
	public Path getProdRootPath() {
		return S8Env.LOCAL.getStackRootPath().resolve(targetName);
	}


	/**
	 * 
	 * @throws IOException
	 * @throws S8CmdException
	 * @throws S8BuildException
	 */
	public void build() throws IOException, S8CmdException, S8BuildException {



		Path repositoryPath = S8Env.LOCAL.getCodebaseRootPath().resolve(targetName);

		S8CommandLauncher cmd = new S8CommandLauncher(repositoryPath);

		System.out.println("---- <building module: " + targetName + " > ----");



		cmd.cleanUp("forge", false);

		cmd.createDirectories("forge/java", "forge/classes");

		/* sources */
		if (!cmd.isPresent("sources")) {
			throw new S8BuildException("Missing sources for " + targetName);
		}
		cmd.copyAll("sources", "forge/java/" + javaName);

		/* demos */
		if (cmd.isPresent("demos")) {
			cmd.copyAll("demos", "forge/java/" + javaName);
		}

		/* tools */
		if (cmd.isPresent("tools")) {
			cmd.copyAll("tools", "forge/java/" + javaName);
		}

		/* dev-ops */
		if (cmd.isPresent("dev-ops")) {
			cmd.copyAll("dev-ops", "forge/java/" + javaName);
		}

		/**
		 * <arg value="--module-path" /> <arg value="${dependencies}" />
		 * <arg value="-d" /> <arg value="forge/classes" />
		 * <arg value="--module-source-path" /> <arg value="forge/java" />
		 * <arg value="--module" /> <arg value="${module}" />
		 */

		String moduleClassPath = classPathGen.buildClassPath();

		String javaHome = S8BuildEnvironment.LOCAL.getJavaHome();

		S8CmdOutput compileOutput = cmd.run(javaHome + "/bin/javac",
				// path.toFile().getPath(), /* , dir="${basedir}"> */
				"--module-path", moduleClassPath, // "${dependencies}" />
				"-d", CLASSES_PATH, "--module-source-path", SOURCES_PATH, "--module", javaName);

		compileOutput.print("Compile sources");

		if(compileOutput.exitValue != 0) {
			throw new S8BuildException(compileOutput.errorMessage);
		}


		/*
		 * <target name="package-jar" depends="compile"> <exec
		 * executable="${javahome}/bin/jar" dir="${basedir}"> <arg value="-c" /> <arg
		 * value="--file=${jar-path}" /> <arg value="-C" /> <arg
		 * value="forge/classes/${module}" /> <arg value="." /> </exec> </target>
		 */

		MetaInf metaInf = new MetaInf();
		metaInf.author = "AlphaVentor";
		dependencies.forEachTargetName(targetName -> metaInf.dependencies.add("../../" + targetName + "/classes/" + getJarName(targetName)));
		metaInf.author = codebaseProperties.getAuthor();
		metaInf.mainClass = codebaseProperties.getMainClass();
		Path manifestAbsolutePath = cmd.path.resolve("forge/meta-inf/MANIFEST.MF");
		metaInf.generate(manifestAbsolutePath);

		Path moduleStackPath = S8Env.LOCAL.getStackRootPath().resolve(targetName);
		

		String jarAbsolutePathname = moduleStackPath.resolve(STACK_CLASSES_PATHNAME).resolve(getJarName())
				.toString();

		/*
		 * cmd.run(javaHome + "/bin/jar", "-c", "--file="+jarAbsolutePathname,
		 * //"${dependencies}" /> "-C", "forge/classes/"+javaName,
		 * ".").print("create jar");
		 */
		// jar cfm myapp.jar meta-inf/MANIFEST.MF -C classes .

		S8CmdOutput jarBuildOutput = cmd.run(javaHome + "/bin/jar", "cfm", jarAbsolutePathname, // "${dependencies}" />
				"forge/meta-inf/MANIFEST.MF", "-C", "forge/classes/" + javaName, ".");


		jarBuildOutput.print("create jar");

		if(jarBuildOutput.exitValue != 0) {
			throw new S8BuildException(compileOutput.errorMessage);
		}


		/* <web-sources> */


		DevToProdTransfer transfer = new DevToProdTransfer(targetName);


		stackProperties = codebaseProperties.deriveStack(gitInfo.extractProperties());

		transfer.copyAll("sources", "sources", 256);

		/* transfer guidelines if present */
		if(transfer.isPresent("guidelines")) {
			transfer.copyAll("guidelines", "guidelines", 256);	
		}
		
		/* transfer cli */
		if(transfer.isPresent("cli")) {
			transfer.copyAll("cli", "cli", 256);	
		}


		if (transfer.isPresent(REPO_WEBSOURCES_PATHNAME)) {

			transfer.createDirectories(STACK_WEBCLASSES_PATHNAME);
			transfer.cleanUp(STACK_WEBCLASSES_PATHNAME, false);
			transfer.copyAll(REPO_WEBSOURCES_PATHNAME, STACK_WEBCLASSES_PATHNAME, 64);
		}

		/* </web-sources> */

		/* <static-assets> */
		if (transfer.isPresent(REPO_ASSETS_PATHNAME)) {

			transfer.cleanUp(STACK_ASSETS_PATHNAME, false);
			transfer.copyAll(REPO_ASSETS_PATHNAME, STACK_ASSETS_PATHNAME, 64);

		}
		/* <static-assets> */
		
		
		/* <bash> */
		if(codebaseProperties.getMainClass() != null) {
			new ExecGenerator(this).generateExecFile();
		}
		
		/* </bash> */
		


		stackProperties.save();
		hasBeenFreshlyBuilt = true;
		System.out.println("---- </building module: " + targetName + " > ----\n\n");
	}




	public ExecGenerator bash() {
		return bashGen;
	}


	@Override
	public String toString() {
		return targetName;
	}





	public StackS8ModuleProperties getBuiltProperties() {
		return stackProperties;
	}


	public LocalGitInfo getGitInfo() {
		return gitInfo;
	}

}
