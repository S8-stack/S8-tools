/**
 * 
 */
/**
 * 
 */
module com.s8.tools {
	

	exports com.s8.tool.build;
	exports com.s8.tool.build.bash;
	exports com.s8.tool.build.classpath;
	exports com.s8.tool.build.cmd;
	exports com.s8.tool.build.env;
	exports com.s8.tool.build.git;
	exports com.s8.tool.build.io;
	exports com.s8.tool.build.props;
	
	requires transitive com.s8.meta.env;
}