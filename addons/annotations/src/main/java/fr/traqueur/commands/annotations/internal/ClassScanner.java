package fr.traqueur.commands.annotations.internal;

import fr.traqueur.commands.annotations.Alias;
import fr.traqueur.commands.annotations.Command;
import fr.traqueur.commands.annotations.Description;
import fr.traqueur.commands.annotations.Execute;
import fr.traqueur.commands.annotations.Permission;
import fr.traqueur.commands.annotations.Requires;
import fr.traqueur.commands.annotations.Subcommand;
import fr.traqueur.commands.annotations.TakeOver;
import fr.traqueur.commands.annotations.Usage;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Reads the commands of a class: their names, their methods and their paths, checked but not yet built. */
public final class ClassScanner {

    private static final List<Class<? extends Annotation>> COMMAND_LEVEL = List.of(
            Description.class, Permission.class, Alias.class, Usage.class, Requires.class, TakeOver.class);

    private ClassScanner() {
    }

    /**
     * Reads the commands of an object's class.
     *
     * @param instance the object
     * @return its root commands
     */
    public static List<ScannedCommand> scan(Object instance) {
        Class<?> type = instance.getClass();
        List<Method> methods = Arrays.stream(type.getDeclaredMethods())
                .filter(method -> !method.isSynthetic())
                .sorted(Comparator.comparing(Method::getName).thenComparing(AnnotationError::describe))
                .toList();
        Command command = type.getAnnotation(Command.class);
        return command != null ? List.of(scanClass(type, command, instance, methods)) : scanMethods(type, instance, methods);
    }

    private static ScannedCommand scanClass(Class<?> type, Command command, Object instance, List<Method> methods) {
        String name = word(command.value(), command.value(), type);
        Method execute = null;
        Map<List<String>, Method> subcommands = new TreeMap<>(Comparator.comparing(path -> String.join(" ", path)));
        for (Method method : methods) {
            checkRole(name, method);
            if (method.isAnnotationPresent(Execute.class)) {
                execute = execute(name, method, execute);
            }
            Subcommand subcommand = method.getAnnotation(Subcommand.class);
            if (subcommand != null) {
                addSubcommand(name, method, subcommand, subcommands);
            }
        }
        if (execute == null && subcommands.isEmpty()) {
            throw AnnotationError.of(name, type, "the command has neither an @Execute nor a @Subcommand method");
        }
        return new ScannedCommand(name, type, instance, execute, new LinkedHashMap<>(subcommands));
    }

    /** A method of a command class is its @Execute, a @Subcommand, or neither, but never a @Command. */
    private static void checkRole(String name, Method method) {
        if (method.isAnnotationPresent(Command.class)) {
            throw AnnotationError.of(name, method, "@Command is on the class: a method of it is @Execute or @Subcommand");
        }
        if (method.isAnnotationPresent(Execute.class) && method.isAnnotationPresent(Subcommand.class)) {
            throw AnnotationError.of(name, method, "a method is either @Execute or @Subcommand");
        }
    }

    /** The @Execute method of a command: only one, and without the annotations that go on the class. */
    private static Method execute(String name, Method method, Method previous) {
        if (previous != null) {
            throw AnnotationError.of(name, method, "the command already runs " + AnnotationError.describe(previous));
        }
        for (Class<? extends Annotation> annotation : COMMAND_LEVEL) {
            if (method.isAnnotationPresent(annotation)) {
                throw AnnotationError.of(name, method, "@" + annotation.getSimpleName() + " of the command goes on the class");
            }
        }
        return method;
    }

    /** Adds a @Subcommand method under its path, which no other method runs. */
    private static void addSubcommand(String name, Method method, Subcommand subcommand,
                                      Map<List<String>, Method> subcommands) {
        List<String> path = path(subcommand.value(), name, method);
        if (method.isAnnotationPresent(TakeOver.class)) {
            throw AnnotationError.of(name, method, "@TakeOver is for a root command");
        }
        Method previous = subcommands.put(path, method);
        if (previous != null) {
            throw AnnotationError.of(name + " " + String.join(" ", path), method,
                    "the subcommand is also run by " + AnnotationError.describe(previous));
        }
    }

    private static List<ScannedCommand> scanMethods(Class<?> type, Object instance, List<Method> methods) {
        List<ScannedCommand> commands = new ArrayList<>();
        for (Method method : methods) {
            if (method.isAnnotationPresent(Execute.class) || method.isAnnotationPresent(Subcommand.class)) {
                throw AnnotationError.of(type.getSimpleName(), method,
                        "@Execute and @Subcommand belong to a class annotated with @Command");
            }
            Command command = method.getAnnotation(Command.class);
            if (command != null) {
                String name = word(command.value(), command.value(), method);
                commands.add(new ScannedCommand(name, method, instance, method, Map.of()));
            }
        }
        if (commands.isEmpty()) {
            throw AnnotationError.of(type.getSimpleName(), type, "neither the class nor a method is annotated with @Command");
        }
        return commands;
    }

    private static List<String> path(String value, String command, Method method) {
        List<String> path = Arrays.stream(value.trim().split(" +")).filter(word -> !word.isEmpty()).toList();
        if (path.isEmpty()) {
            throw AnnotationError.of(command, method, "@Subcommand has no path");
        }
        return path;
    }

    private static String word(String value, String path, Object where) {
        if (value.isBlank() || value.trim().contains(" ")) {
            String problem = "the name of a command is one word, not '" + value + "'";
            throw where instanceof Method method ? AnnotationError.of(path, method, problem)
                    : AnnotationError.of(path, (Class<?>) where, problem);
        }
        return value.trim();
    }
}
