package fr.traqueur.commands.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A root command. On a class, the class is the command: {@link Execute} runs it and {@link Subcommand} adds its
 * subcommands. On a method of a class without {@code @Command}, the method is a command on its own.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Command {

    /**
     * The name of the command, one word.
     *
     * @return the name
     */
    String value();
}
