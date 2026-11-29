package com.s8.tools.test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Discovers and executes S8 tests by reflection.
 * <p>
 * Start from one or more root classes annotated with {@link S8TestGroup}.
 * The runner traverses the {@code others} graph, collects all static {@link S8Test}
 * methods, builds the testing plane, and runs everything.
 * <p>
 * No external dependencies. Tests are static no-arg methods that return boolean.
 * true = passed, false = failed. Any thrown exception is also a failure.
 */
public final class S8TestRunner {

    private S8TestRunner() {}


   
    /**
     * Discover and run all tests reachable from the given root groups.
     * Prints a concise report to stdout and returns the summary.
     */
    public static Summary run(Class<?>... roots) {
        List<TestResult> results = execute(roots);
        Summary summary = new Summary(results);

        // Print report grouped
        System.out.println("=== S8 Test Plane ===");
        String currentGroup = null;
        for (TestResult r : results) {
            if (!r.group.equals(currentGroup)) {
                if (currentGroup != null) {
                    System.out.println("</Group: " + currentGroup + ">");
                }
                currentGroup = r.group;
                System.out.println("<Group: " + currentGroup + ">");
            }
            String status = r.passed ? "PASS" : "FAIL";
            String time = String.format("%.3f ms", r.durationNanos / 1_000_000.0);
            String extra = r.passed ? "" : " - " + (r.failure != null ? r.failure.getMessage() : "unknown");
            System.out.println(String.format("[%s] %s (%s) / %s%s", status, r.name, r.goal, time, extra));
            if (!r.passed && r.failure != null) {
                StackTraceElement[] stack = r.failure.getStackTrace();
                int limit = Math.min(5, stack.length);
                for (int i = 0; i < limit; i++) {
                    System.out.println("    at " + stack[i]);
                }
                if (stack.length > limit) {
                    System.out.println("    ...");
                }
            }
        }
        if (currentGroup != null) {
            System.out.println("</Group: " + currentGroup + ">");
        }
        System.out.println("\n=== " + summary + " ===");
        if (!summary.allPassed()) {
            System.out.println("FAILURES!");
        }
        return summary;
    }

    /**
     * Same as {@link #run} but silent (no console output). Returns the summary.
     */
    public static Summary runQuiet(Class<?>... roots) {
        return new Summary(execute(roots));
    }

    private static List<TestResult> execute(Class<?>... roots) {
        // 1. Traverse groups
        Set<Class<?>> groups = discoverGroups(roots);

        // 2. Collect tests (preserve insertion order roughly by group)
        Map<Class<?>, List<Method>> testsByGroup = new LinkedHashMap<>();
        for (Class<?> group : groups) {
            List<Method> methods = collectTests(group);
            if (!methods.isEmpty()) {
                testsByGroup.put(group, methods);
            }
        }

        // 3. Run
        List<TestResult> results = new ArrayList<>();
        for (Map.Entry<Class<?>, List<Method>> e : testsByGroup.entrySet()) {
            Class<?> group = e.getKey();
            String groupName = groupName(group);
            for (Method method : e.getValue()) {
                results.add(runOne(groupName, method));
            }
        }
        return results;
    }

    private static Set<Class<?>> discoverGroups(Class<?>... roots) {
        Set<Class<?>> visited = new HashSet<>();
        List<Class<?>> queue = new ArrayList<>();
        for (Class<?> root : roots) {
            if (root != null) queue.add(root);
        }
        while (!queue.isEmpty()) {
            Class<?> current = queue.remove(0);
            if (!visited.add(current)) continue;

            S8TestGroup annotation = current.getAnnotation(S8TestGroup.class);
            if (annotation != null) {
                for (Class<?> other : annotation.others()) {
                    if (other != null && !visited.contains(other)) {
                        queue.add(other);
                    }
                }
            }
            // Also follow if someone puts a non-annotated class in others – still visit it
        }
        return visited;
    }

    private static List<Method> collectTests(Class<?> clazz) {
        List<Method> tests = new ArrayList<>();
        for (Method method : clazz.getDeclaredMethods()) {
            if (!method.isAnnotationPresent(S8Test.class)) {
                continue;
            }
            // Validate strictly and reject verbosely
            String reason = null;
            if (!Modifier.isStatic(method.getModifiers())) {
                reason = "must be static";
            } else if (method.getParameterCount() != 0) {
                reason = "must take no parameters";
            } else if (method.getReturnType() != boolean.class) {
                reason = "must return boolean";
            } else {
                S8Test ann = method.getAnnotation(S8Test.class);
                if (ann.name() == null || ann.name().isBlank()) {
                    reason = "must have a non-empty name";
                } else if (ann.goal() == null || ann.goal().isBlank()) {
                    reason = "must have a non-empty goal";
                }
            }
            if (reason != null) {
                System.err.println("Rejecting @S8Test " + clazz.getName() + "." + method.getName()
                        + ": " + reason);
                continue;
            }
            method.setAccessible(true);
            tests.add(method);
        }
        // Stable order by name
        tests.sort((a, b) -> a.getName().compareTo(b.getName()));
        return tests;
    }

    private static TestResult runOne(String groupName, Method method) {
        S8Test ann = method.getAnnotation(S8Test.class);
        String name = ann.name();
        String goal = ann.goal();

        long start = System.nanoTime();
        Throwable failure = null;
        boolean passed = false;
        try {
            Object result = method.invoke(null); // static
            if (result instanceof Boolean b) {
                passed = b;
                if (!passed) {
                    failure = new AssertionError("returned false");
                }
            } else {
                // should not happen after validation
                failure = new AssertionError("unexpected return type");
            }
        } catch (java.lang.reflect.InvocationTargetException ite) {
            failure = ite.getCause() != null ? ite.getCause() : ite;
        } catch (Throwable t) {
            failure = t;
        }
        long duration = System.nanoTime() - start;

        return new TestResult(groupName, name, goal, failure == null, failure, duration);
    }

    private static String groupName(Class<?> clazz) {
        S8TestGroup ann = clazz.getAnnotation(S8TestGroup.class);
        if (ann == null || ann.name() == null || ann.name().isBlank()) {
            System.err.println("Rejecting group " + clazz.getName() + ": missing required name");
            return clazz.getSimpleName(); // still process but flag
        }
        return ann.name();
    }

    // Convenience entry point for quick runs
    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: S8TestRunner <fully.qualified.RootGroup1> [<RootGroup2> ...]");
            System.exit(2);
        }
        Class<?>[] roots = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            try {
                roots[i] = Class.forName(args[i]);
            } catch (ClassNotFoundException e) {
                System.err.println("Class not found: " + args[i]);
                System.exit(1);
            }
        }
        Summary s = run(roots);
        System.exit(s.allPassed() ? 0 : 1);
    }
}
