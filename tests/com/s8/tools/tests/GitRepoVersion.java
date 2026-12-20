package com.s8.tools.tests;

import java.nio.file.Files;
import java.nio.file.Path;

import com.s8.tools.git.LocalGitInfo;

/**
 * Barebone example: inspect a local Git checkout and report its "GitHub version".
 *
 * What this program reports:
 *   - commit SHA (full + short)
 *   - current branch (or DETACHED)
 *   - git describe (nearest tag + distance, the usual "version string")
 *   - origin remote URL
 *   - parsed GitHub owner/repo
 *   - latest published GitHub release tag (optional HTTP call)
 *
 * Requires:
 *   - Java 11+
 *   - git on PATH
 *
 * Usage:
 *   javac GitRepoVersion.java
 *   java GitRepoVersion [path-to-checkout]
 *
 * If no path is given, the current working directory is used.
 */
public class GitRepoVersion {


    public static void main(String[] args) throws Exception {
        Path repoDir = (args.length > 0 ? Path.of(args[0]) : Path.of(".")).toAbsolutePath().normalize();

        if (!Files.isDirectory(repoDir)) {
            System.err.println("Not a directory: " + repoDir);
            System.exit(1);
        }

        LocalGitInfo local = LocalGitInfo.read(repoDir);
        System.out.println("Local checkout: " + repoDir);
        System.out.println("  branch     : " + local.branch);
        System.out.println("  commit     : " + local.fullSha);
        System.out.println("  short      : " + local.shortSha);
        System.out.println("  describe   : " + local.describe());
        System.out.println("  dirty      : " + local.isDirty());
        System.out.println("  origin     : " + local.originUrl.orElse("(no origin remote)"));

       
    }

   


  
}
