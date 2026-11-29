package com.s8.tools.test;

/**
 * Minimal assertion helpers for S8 tests (no external dependencies).
 * Failed assertions throw {@link AssertionError}, which the runner treats as a test failure.
 */
public final class S8Assert {

    private S8Assert() {}

    public static void that(boolean condition) {
        that(condition, null);
    }

    public static void that(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message != null ? message : "Assertion failed");
        }
    }

    public static void equals(Object expected, Object actual) {
        equals(expected, actual, null);
    }

    public static void equals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            String msg = message != null ? message + " " : "";
            throw new AssertionError(msg + "expected: <" + expected + "> but was: <" + actual + ">");
        }
    }

    public static void notNull(Object value) {
        notNull(value, null);
    }

    public static void notNull(Object value, String message) {
        that(value != null, message != null ? message : "expected non-null");
    }

    public static void fail(String message) {
        throw new AssertionError(message);
    }
}
