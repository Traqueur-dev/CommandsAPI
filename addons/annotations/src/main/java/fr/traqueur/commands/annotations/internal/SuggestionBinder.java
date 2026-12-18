package fr.traqueur.commands.annotations.internal;

import fr.traqueur.commands.suggestion.Suggestion;
import fr.traqueur.commands.suggestion.SuggestionProvider;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;

/**
 * Links {@code @Suggest} to its method, and checks its signature: it takes the sender and the text typed so far,
 * the sender alone, or nothing, and returns a {@code List<String>} or a {@code List<Suggestion>}.
 */
final class SuggestionBinder {

    private SuggestionBinder() {
    }

    static <S> SuggestionProvider<S> bind(String methodName, Object instance, Class<?> senderType, Method command,
                                          String argument, String path) {
        Method method = find(methodName, instance, command, argument, path);
        int arity = method.getParameterCount();
        checkSignature(method, senderType, command, argument, path);
        boolean strings = returnsListOf(method, String.class);
        MethodInvoker invoker = MethodInvoker.of(method, instance, path);
        return (sender, input) -> suggestions(invoke(invoker, arguments(arity, sender, input), argument), strings);
    }

    /** The one method of the instance that a {@code @Suggest} names. */
    private static Method find(String methodName, Object instance, Method command, String argument, String path) {
        List<Method> found = Arrays.stream(instance.getClass().getDeclaredMethods())
                .filter(method -> method.getName().equals(methodName) && !method.isSynthetic())
                .toList();
        if (found.isEmpty()) {
            throw AnnotationError.of(path, command, argument,
                    "@Suggest(\"" + methodName + "\") names no method of " + instance.getClass().getSimpleName());
        }
        if (found.size() > 1) {
            throw AnnotationError.of(path, command, argument,
                    "@Suggest(\"" + methodName + "\") names several methods: give them other names");
        }
        return found.getFirst();
    }

    /** A suggestion method takes (sender, input), (sender) or nothing, and returns strings or suggestions. */
    private static void checkSignature(Method method, Class<?> senderType, Method command, String argument, String path) {
        Class<?>[] parameters = method.getParameterTypes();
        boolean badSender = parameters.length >= 1 && !parameters[0].isAssignableFrom(senderType);
        boolean badInput = parameters.length == 2 && !String.class.equals(parameters[1]);
        if (parameters.length > 2 || badSender || badInput) {
            throw AnnotationError.of(path, command, argument, AnnotationError.describe(method)
                    + " takes (" + senderType.getSimpleName() + ", String), (" + senderType.getSimpleName() + ") or nothing");
        }
        if (!returnsListOf(method, String.class) && !returnsListOf(method, Suggestion.class)) {
            throw AnnotationError.of(path, command, argument, AnnotationError.describe(method)
                    + " returns a List<String> or a List<Suggestion>");
        }
    }

    private static Object[] arguments(int arity, Object sender, String input) {
        return switch (arity) {
            case 0 -> new Object[0];
            case 1 -> new Object[]{sender};
            default -> new Object[]{sender, input};
        };
    }

    private static List<?> invoke(MethodInvoker invoker, Object[] arguments, String argument) {
        try {
            return (List<?>) invoker.invoke(arguments);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("The suggestions of '" + argument + "' failed", e);
        }
    }

    private static List<Suggestion> suggestions(List<?> values, boolean strings) {
        if (values == null) {
            return List.of();
        }
        return strings ? values.stream().map(value -> Suggestion.of((String) value)).toList()
                : values.stream().map(Suggestion.class::cast).toList();
    }

    private static boolean returnsListOf(Method method, Class<?> element) {
        Type type = method.getGenericReturnType();
        return type instanceof ParameterizedType parameterized && List.class.equals(parameterized.getRawType())
                && element.equals(parameterized.getActualTypeArguments()[0]);
    }
}
