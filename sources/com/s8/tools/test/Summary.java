package com.s8.tools.test;

import java.util.List;

/** Summary after a run. */
public final class Summary {
    
	public final List<TestResult> results;
    
	public final int passed;
    
	public final int failed;
    
	public final long totalNanos;

    
	public Summary(List<TestResult> results) {
        this.results = List.copyOf(results);
        int p = 0, f = 0;
        long t = 0;
        for (TestResult r : results) {
            if (r.passed) p++; else f++;
            t += r.durationNanos;
        }
        this.passed = p;
        this.failed = f;
        this.totalNanos = t;
    }

    public boolean allPassed() {
        return failed == 0;
    }

    @Override
    public String toString() {
        return String.format("S8 Tests: %d passed, %d failed, %d total (%.3f ms)",
                passed, failed, results.size(), totalNanos / 1_000_000.0);
    }
}
