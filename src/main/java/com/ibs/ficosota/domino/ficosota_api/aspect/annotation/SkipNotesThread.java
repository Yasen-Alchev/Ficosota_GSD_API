package com.ibs.ficosota.domino.ficosota_api.aspect.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to mark methods that should skip Notes thread initialization and termination.
 * Use this annotation on methods that don't require Notes thread management.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface SkipNotesThread {
}
