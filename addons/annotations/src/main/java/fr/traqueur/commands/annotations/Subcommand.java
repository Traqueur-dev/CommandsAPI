package fr.traqueur.commands.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A subcommand of the class's {@link Command}, by its path below the command: {@code "give"}, or
 * {@code "admin reset"} for a subcommand of a subcommand. A path no method runs is a group of subcommands.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
public @interface Subcommand {

    /**
     * The path below the command, words separated by spaces.
     *
     * @return the path
     */
    String value();
}
