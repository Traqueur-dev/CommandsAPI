package fr.traqueur.commands.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The name and the description of an argument. Without it, the name is the name of the Java parameter, which the
 * compiler keeps with {@code -parameters}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER})
public @interface Arg {

    /**
     * The name of the argument.
     *
     * @return the name, or empty for the name of the Java parameter
     */
    String value() default "";

    /**
     * The description of the argument.
     *
     * @return the description
     */
    String description() default "";
}
