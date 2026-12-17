package fr.traqueur.commands.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Bounds a number argument: {@code int}, {@code long} or {@code double}, or their wrappers.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER})
public @interface Range {

    /**
     * The smallest value allowed.
     *
     * @return the minimum
     */
    double min() default Double.NEGATIVE_INFINITY;

    /**
     * The largest value allowed.
     *
     * @return the maximum
     */
    double max() default Double.POSITIVE_INFINITY;
}
