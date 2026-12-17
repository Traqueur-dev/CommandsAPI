package fr.traqueur.commands.annotations.internal;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/**
 * A root command as written: its name, the class or the method that declares it, the object that runs it, the
 * method that runs the command itself, and the method of each subcommand path.
 *
 * @param name        the name of the command
 * @param declaration the class or the method annotated with {@code @Command}, which holds the command-level annotations
 * @param instance    the object the methods are called on
 * @param execute     the method that runs the command itself, or {@code null}
 * @param subcommands the method of each subcommand, by path, in the order of the paths
 */
public record ScannedCommand(String name, AnnotatedElement declaration, Object instance, Method execute,
                             Map<List<String>, Method> subcommands) {
}
