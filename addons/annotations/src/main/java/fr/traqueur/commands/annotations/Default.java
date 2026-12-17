package fr.traqueur.commands.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Makes an argument optional, with a value used when it is left out. The text is converted by the type of the
 * argument when the command is registered.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER})
public @interface Default {

    /**
     * The value, as a sender would type it.
     *
     * @return the value
     */
    String value();
}
