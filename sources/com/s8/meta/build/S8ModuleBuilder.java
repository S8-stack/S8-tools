package com.s8.meta.build;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map.Entry;

import com.s8.meta.build.cmd.S8CmdException;
import com.s8.meta.build.cmd.S8CommandLauncher;
import com.s8.meta.build.env.S8BuildEnvironment;
import com.s8.meta.build.io.DevToProdTransfer;
import com.s8.meta.build.props.S8ModuleBuildProps;
import com.s8.meta.env.environment.S8Env;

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
	

	
	private final S8ModuleBuildProps props;
	
	private final boolean isBuildRequired;
	
	public final S8ModuleDependencies dependencies;

	private S8ModuleBashGenerator bashGen;

	private String javaName;



	private boolean isBuilt = false;
	
	

	/**
	 * 
	 * 
	 * @param JAVA_home
	 * @param cmdPathname
	 * @throws S8BuildException
	 * @throws IOException 
	 */
	public S8ModuleBuilder(S8BuildContext context, String targetName, S8ModuleBuildProps props, boolean isBuildRequired) throws S8BuildException, IOException {
		super();

		this.context = context;
		this.targetName = targetName;
		this.props = props;
		this.isBuildRequired = isBuildRequired;
		
		dependencies = new S8ModuleDependencies(context, this);
		
		initialize();
	}
	
	
	
	private void initialize() throws S8BuildException, IOException {
		
		if (props.getTargetName() == null) {
			throw new S8BuildException("[S8ModuleBuilder] config declared module name MUST be non-null.");
		}

		if (!props.getTargetName().equals(targetName)) {
			throw new S8BuildException("[S8ModuleBuilder] config declared module name (" + props.getTargetName()
					+ ") is conflicting with " + "prompted name (" + targetName + ").");
		}

		this.javaName = props.getJavaName();

		System.out.println(targetName + " module : config file loaded");
		/* </load config> */
	}


	
	
	public boolean isBuildRequired() {
		return isBuildRequired;
	}
	


	public S8ModuleBuildProps getProperties() throws S8BuildException, IOException {
		return props;
	}
	

	public boolean isBuildable() throws S8BuildException, IOException {
		return dependencies.isBuildable();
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

		String moduleClassPath = buildModuleClassPath();

		String javaHome = S8BuildEnvironment.LOCAL.getJavaHome();

		cmd.run(javaHome + "/bin/javac",
				// path.toFile().getPath(), /* , dir="${basedir}"> */
				"--module-path", moduleClassPath, // "${dependencies}" />
				"-d", CLASSES_PATH, "--module-source-path", SOURCES_PATH, "--module", javaName).print("compile");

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

		cmd.run(javaHome + "/bin/jar", "cfm", jarAbsolutePathname, // "${dependencies}" />
				"forge/meta-inf/MANIFEST.MF", "-C", "forge/classes/" + javaName, ".").print("create jar");

		/* <web-sources> */
		

		DevToProdTransfer transfer = new DevToProdTransfer(targetName);
		
		transfer.copyFile("build.properties");
		
		transfer.copyAll("sources", "sources", 256);
		
		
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
	}
	

	
	/**
	 * 
	 * @return
	 */
	public boolean isBuilt() {
		return isBuilt;
	}
	
	

	private String buildModuleClassPath() throws S8BuildException, IOException {
		
		
		StringBuilder classPathBuilder = new StringBuilder();

		int n = dependencies.getNumber(), i = 0;
		
		for (Entry<String, S8ModuleBuilder> entry : dependencies.set()) {

			String dependencyTargetName = entry.getKey();
			
			String dependencyPath = S8Env.LOCAL.getProdRootPath().resolve(dependencyTargetName)
					.resolve(STACK_CLASSES_PATHNAME).resolve(dependencyTargetName + JAR_EXTENSION).toString();

			classPathBuilder.append(dependencyPath);
			if (i < n - 1) {
				classPathBuilder.append(":");
			}
			i++;
		}
		return classPathBuilder.toString();
	}
	

	public S8ModuleBashGenerator getBash() {
		if (bashGen == null) {
			bashGen = new S8ModuleBashGenerator(this);
		}
		return bashGen;
	}

	
	@Override
	public String toString() {
		return targetName;
	}



	public boolean isRebuildForced() {
		return context.isRebuildForced();
	}
	

	
	

}
