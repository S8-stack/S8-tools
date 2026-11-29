package com.s8.tools.test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a static method as an S8 test.
 * The method must be static, take no arguments, and return boolean.
 * Both {@code name} and {@code goal} are required.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface S8Test {
	
    /** Human-readable name of the test. */
    String name();

    /** Short sentence stating what is being tested. */
    String goal();
}
