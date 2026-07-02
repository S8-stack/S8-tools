package com.s8.meta.build;

import java.io.IOException;
import java.nio.file.Path;

import com.s8.meta.build.bash.BashGenerator;
import com.s8.meta.build.classpath.ClassPathGen;
import com.s8.meta.build.cmd.S8CmdException;
import com.s8.meta.build.cmd.S8CmdOutput;
import com.s8.meta.build.cmd.S8CommandLauncher;
import com.s8.meta.build.env.S8BuildEnvironment;
import com.s8.meta.build.io.DevToProdTransfer;
import com.s8.meta.build.io.IoUtilities;
import com.s8.meta.build.props.S8ModuleBuildProps;
import com.s8.meta.env.environment.S8Env;
import com.s8.meta.env.environment.S8Mode;

/**
 * 
 */
public class S8ModuleBuilder {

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

	
	public final S8BuildContext context;
	

	public final String targetName;
	
	public final String javaName;
	

	
	private final S8ModuleBuildProps props;
	
	
	public final S8ModuleDependencies dependencies;

	public final BashGenerator bashGen;
	
	public final  ClassPathGen classPathGen;



	
	
	public static S8ModuleBuilder build(S8BuildContext context, String targetName) throws S8BuildException, IOException {
		
		boolean hasDevSources = false;
		boolean hasProdClasses = false;
		
		S8ModuleBuildProps props = null;
		
		/* determine if building module is required */
		if(IoUtilities.hasDevSources(targetName)) {
			props = S8ModuleBuildProps.load(S8Mode.DEV, targetName);
			hasDevSources = true;
		}
		
		if(IoUtilities.hasProdClasses(targetName)) {
			if(props == null) { props = S8ModuleBuildProps.load(S8Mode.PROD, targetName); }
			hasProdClasses = true;
		}
		
		if(!hasDevSources && !hasProdClasses) { throw new S8BuildException("Unbuildable module, no sources nor classes : "+targetName); }
		
		if(props == null) { throw new S8BuildException("Missing dependency : "+targetName); }
		
		if (props.getTargetName() == null) {
			throw new S8BuildException("[S8ModuleBuilder] config declared module name MUST be non-null.");
		}

		if (!props.getTargetName().equals(targetName)) {
			throw new S8BuildException("[S8ModuleBuilder] config declared module name (" + props.getTargetName()
					+ ") is conflicting with " + "prompted name (" + targetName + ").");
		}
		
		System.out.println(targetName + " module : config file loaded");
		
		return new S8ModuleBuilder(context, props, hasDevSources, hasProdClasses);
		
	}
	
	
	private boolean hasDevSources = false;
	
	private boolean hasProdClasses = false;

	private boolean isBuilt = false;
	

	/**
	 * 
	 * 
	 * @param JAVA_home
	 * @param cmdPathname
	 * @throws S8BuildException
	 * @throws IOException 
	 */
	public S8ModuleBuilder(S8BuildContext context, S8ModuleBuildProps props, boolean hasDevSources, boolean hasProdClasses) throws S8BuildException, IOException {
		super();

		this.context = context;
		this.props = props;
		this.targetName = props.getTargetName();
		this.javaName = props.getJavaName();
		this.hasDevSources = hasDevSources;
		this.hasProdClasses = hasProdClasses;
		
		
		dependencies = new S8ModuleDependencies(context, this);
		
		classPathGen = new ClassPathGen(this);
		
		bashGen = new BashGenerator(this);
	}
	
	
	


	public S8ModuleBuildProps getProperties() throws S8BuildException, IOException {
		return props;
	}
	

	public boolean isBuildable() throws S8BuildException, IOException {
		return hasDevSources && dependencies.isBuildable();
	}

	
	/**
	 * 
	 * @return module prod path
	 */
	public Path getProdRootPath() {
		return S8Env.LOCAL.getProdRootPath().resolve(targetName);
	}


	/**
	 * 
	 * @throws IOException
	 * @throws S8CmdException
	 * @throws S8BuildException
	 */
	public void build() throws IOException, S8CmdException, S8BuildException {
		
		

		Path repositoryPath = S8Env.LOCAL.getDevRootPath().resolve(targetName);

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
		dependencies.forEachTargetName(targetName -> metaInf.dependencies.add("../../" + targetName + "/classes/" + targetName + ".jar"));
		metaInf.author = props.getAuthor();
		metaInf.mainClass = props.getMainClass();
		Path manifestAbsolutePath = cmd.path.resolve("forge/meta-inf/MANIFEST.MF");
		metaInf.generate(manifestAbsolutePath);

		Path moduleStackPath = S8Env.LOCAL.getProdRootPath().resolve(targetName);

		String jarAbsolutePathname = moduleStackPath.resolve(STACK_CLASSES_PATHNAME).resolve(targetName + JAR_EXTENSION)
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
		
		transfer.copyFile("build.properties");
		
		transfer.copyAll("sources", "sources", 256);
		
		/* transfer guidelines if present */
		if(transfer.isPresent("guidelines")) {
			transfer.copyAll("guidelines", "guidelines", 256);	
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

		System.out.println("---- </building module: " + targetName + " > ----\n\n");

		isBuilt = true;
		hasProdClasses = true;
	}
	



	public BashGenerator bash() {
		return bashGen;
	}

	
	@Override
	public String toString() {
		return targetName;
	}


	
	public boolean hasDevSources() {
		return hasDevSources;
	}
	
	public boolean hasProdClasses() {
		return hasProdClasses;
	}


	public boolean isBuilt() {
		return isBuilt;
	}

	

}
