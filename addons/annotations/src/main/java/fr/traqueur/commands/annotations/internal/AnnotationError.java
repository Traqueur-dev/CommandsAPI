package fr.traqueur.commands.annotations.internal;

import fr.traqueur.commands.command.InvalidCommandException;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.stream.Collectors;

/** The errors of the annotations: each one names the command, and the method and the parameter at fault. */
final class AnnotationError {

    private AnnotationError() {
    }

    static InvalidCommandException of(String path, Class<?> type, String problem) {
        return new InvalidCommandException(path, type.getSimpleName() + ": " + problem);
    }

    static InvalidCommandException of(String path, Method method, String problem) {
        return new InvalidCommandException(path, describe(method) + ": " + problem);
    }

    static InvalidCommandException of(String path, Method method, String parameter, String problem) {
        return of(path, method, "parameter '" + parameter + "': " + problem);
    }

    /** {@code ShopCommand#give(CommandSender, Player, int)}. */
    static String describe(Method method) {
        return method.getDeclaringClass().getSimpleName() + "#" + method.getName()
                + Arrays.stream(method.getParameterTypes()).map(Class::getSimpleName)
                .collect(Collectors.joining(", ", "(", ")"));
    }
}
