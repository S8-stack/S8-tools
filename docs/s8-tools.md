# s8-tools

`s8-tools` is the command line for the S8 build tools. The entry point is `com.s8.tools.S8Tools`. The shell wrapper is `S8-tools/cli/s8-tools`.

`s8-tools compile` builds one or more S8 modules from the dev tree and publishes them into the prod stack. `s8-tools stop` stops the local server. `s8-tools update-codebase` runs `git pull` on every repository of the dev tree.

## What it reads

`/etc/s8-conf.properties` defines the two roots:

```
JAVA_HOME = /Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home
dev.stack = /Users/pc/codebase
prod.stack = /Users/pc/stack
```

A module is named by the `target` line in its `build.properties`, not by its Java module name. For the SVG package that line is `target = S8/S8-pkgs-io-SVG`, so the source tree is `/Users/pc/codebase/S8/S8-pkgs-io-SVG` and the published tree is `/Users/pc/stack/S8/S8-pkgs-io-SVG`.

`build.properties` also lists `module.java`, `dependencies` (other target names), and optionally `module.web` and `main`.

## What it writes

For the requested module, and for any dependency whose published build is older than the dev tree:

1. Copy `sources`, and `demos`, `tools`, `dev-ops` when those folders exist, into `forge/java/<module.java>` inside the dev repo.
2. Compile with `javac --module-path <dependency jars> -d forge/classes --module-source-path forge/java --module <module.java>`.
3. Write the jar to `<prod>/<target>/classes/<last-segment>.jar`, for example `/Users/pc/stack/S8/S8-pkgs-io-SVG/classes/S8-pkgs-io-SVG.jar`.
4. Copy `sources` onto the prod module, and copy `web-sources` onto `<prod>/<target>/web-classes`. Also copies `cli`, `guidelines`, and `static-assets` when present.
5. Record the git commit in `<prod>/<target>/_module.properties`.

A dependency is rebuilt when it has no prod build, when the recorded commit does not match the dev checkout, or when the dev checkout is dirty. `-l` / `--lazy` skips that and only builds a module that has never been built.

The wrapper itself does not compile `S8-tools`. It runs the jar already published at `$S8_TOOLS/classes/S8-tools.jar`.

## How to run

```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home
export S8_TOOLS=/Users/pc/stack/S8/S8-tools
s8-tools compile -v S8/S8-pkgs-io-SVG
```

`JAVA_HOME` and `S8_TOOLS` are required. `-v` prints the compiler output. Without it, a success is only the line `✓ S8/S8-pkgs-io-SVG up to date`. Several targets can be passed in one invocation.

A server that loaded the module jar from the prod stack serves scripts from `web-classes`. It reads each script into memory on first use and sends `cache-control: public, max-age=2592000`. After a compile that changes JavaScript or CSS, stop the server and start it again, then hard-reload the browser. A normal reload keeps the previous script.

## start

```bash
s8-tools start Qx/Qx-ng-plants-geo2d
```

This runs `bash` on `<prod stack>/<repository>/_exec.sh`, the script written when the module is built with a `main` class. Words after the repository are passed to that script.

## stop

```bash
s8-tools stop
```

This connects to the local server agent at `/tmp/agent-server.socket`, sends `SHUTDOWN`, and prints the reply (`HAS_SHUTDOWN` when the server exits). The exchange is the one implemented by `LocalAgent.requestShutdown`.

## update-codebase

```bash
s8-tools update-codebase
```

This runs `git pull` in every repository of the dev tree. A repository is a directory holding a `.git`, at most two levels below the codebase root, for example `/Users/pc/codebase/S8/S8-API`. Eight pulls run at the same time. One line is printed per repository, in name order, then a summary:

```
✓ S8/S8-API        already up to date
↑ S8/S8-tools      db74147 -> 4c1e9aa
– S8/S8-scratch    no origin remote
```

`↑` is a repository that moved to a new commit, `–` one that was skipped because it has no `origin` remote, `✗` a failed pull, followed by what git printed. The exit status is 1 when a pull failed.

The pulls are not interactive: a repository that would ask for credentials fails instead of waiting, and a pull that needs a merge commit keeps git's default message.
