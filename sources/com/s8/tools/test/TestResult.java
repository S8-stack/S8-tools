package com.s8.tools.test;

/** Result of a single test execution. */
public final class TestResult {
    
	public final String group;
    
	public final String name;
    
	public final String goal;
    
	public final boolean passed;
    
	public final Throwable failure; // null if passed
    
	public final long durationNanos;

    
	public TestResult(String group, String name, String goal, boolean passed, Throwable failure, long durationNanos) {
        this.group = group;
        this.name = name;
        this.goal = goal;
        this.passed = passed;
        this.failure = failure;
        this.durationNanos = durationNanos;
    }

    @Override
    public String toString() {
        String status = passed ? "PASS" : "FAIL";
        String time = String.format("%.3f ms", durationNanos / 1_000_000.0);
        String extra = passed ? "" : " - " + (failure != null ? failure.getMessage() : "unknown");
        return String.format("[%s] %s (%s) / %s%s", status, name, goal, time, extra);
    }
}