package com.s8.tools.props;

import java.util.Properties;

import com.s8.tools.git.LocalGitInfo;

/**
 * 
 */
public class GitProperties {


	public final static String COMMENT= "Git local info";
	public final static String ORIGIN_KEY = "git.origin";
	public final static String BRANCH_KEY = "git.branch";
	public final static String COMMIT_KEY = "git.commit";

	private String origin;

	/**
	 * GIT branch
	 */
	private String branch;


	/**
	 * GIT version on branch
	 */
	private String commit;



	public GitProperties(String origin, String branch, String commit) {
		super();
		this.origin = origin;
		this.branch = branch;
		this.commit = commit;
	}


	public String getOrigin() {
		return origin;
	}

	public String getBranch() {
		return branch;
	}


	public String getCommit() {
		return commit;
	}
	
	
	public boolean isMatching(LocalGitInfo info, boolean isVerbose) {
		
		
		if(info.originUrl.get()!=null && origin!=null) {
			if(!info.originUrl.get().equals(origin)) {
				if(isVerbose) { System.out.println("Git not matching for origin : stack = " +  origin + ", codebase = " + info.originUrl.get()); }
				return false;
			}
		}
		else {
			if(isVerbose) { System.out.println("Git not matching for origin : stack = " +  origin + ", codebase = " + info.originUrl.get()); }
			return false;
		}
		
		if(info.branch!=null && branch!=null) {
			if(!info.branch.equals(branch)) {
				if(isVerbose) { System.out.println("Git not matching for branch : stack = " +  branch + ", codebase = " + info.branch); }
				return false;
			}
		}
		else {
			if(isVerbose) { System.out.println("Git not matching for branch : stack = " +  branch + ", codebase = " + info.branch); }
			return false;
		}
		
		if(info.fullSha!=null && commit!=null) {
			if(!info.fullSha.equals(commit)) {
				if(isVerbose) { System.out.println("Git not matching for commit : stack = " +  commit + ", codebase = " + info.fullSha); }
				return false;
			}
		}
		else {
			if(isVerbose) { System.out.println("Git not matching for commit : stack = " +  commit + ", codebase = " + info.fullSha); }
			return false;
		}
		
		return true;
	}

	public static GitProperties load(Properties properties) {


		String origin = properties.getProperty(ORIGIN_KEY);

		String branch = properties.getProperty(BRANCH_KEY);

		String commit = properties.getProperty(COMMIT_KEY);

		return new GitProperties(origin, branch, commit);
	}


	public void save(StringBuilder b) {
		appendComment(b, COMMENT);
		appendProperty(b, ORIGIN_KEY, origin);
		appendProperty(b, BRANCH_KEY, branch);
		appendProperty(b, COMMIT_KEY, commit);
	}
	

	public static void appendComment(StringBuilder builder, String text) {
		if(builder.length() > 0) {
			builder.append("\n\n");
		}
		builder.append("# "); builder.append(text); builder.append('\n');
		
	}


	public static void appendProperty(StringBuilder builder, String key, String value) {
		if(value != null) {
			builder.append(key); builder.append(" = "); builder.append(value); builder.append('\n');	
		}
	}
	
	
	public void print(StringBuilder b) {
		b.append("\t - git status of the prod code code:");
		b.append(origin);
		b.append(", ");
		b.append(branch);
		b.append(" [");
		b.append(commit);
		b.append("]\n");
	}
}
