package fr.traqueur.commands.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Suggests the values of an argument with a method of the same class, named by this annotation. The method takes
 * the sender and the text typed so far, the sender alone, or nothing; it returns a {@code List<String>} or a
 * {@code List<Suggestion>}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER})
public @interface Suggest {

    /**
     * The name of the method.
     *
     * @return the name
     */
    String value();
}
