package com.s8.tools.test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class as an S8 test group.
 * Use the {@code others} attribute to reference additional test group classes
 * that should be discovered and included in the testing plane.
 * The {@code name} is required.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface S8TestGroup {

	

    /** Human-readable name of the group. Required. */
    String name();
	
	
	/**
     * Other test group classes to include. Traversal follows these references
     * (cycles are detected and ignored).
     */
    Class<?>[] others() default {};

}
