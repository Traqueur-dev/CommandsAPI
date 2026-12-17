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
        List<Method> found = Arrays.stream(instance.getClass().getDeclaredMethods())
                .filter(method -> method.getName().equals(methodName) && !method.isSynthetic())
                .toList();
        if (found.size() != 1) {
            throw AnnotationError.of(path, command, argument, found.isEmpty()
                    ? "@Suggest(\"" + methodName + "\") names no method of " + instance.getClass().getSimpleName()
                    : "@Suggest(\"" + methodName + "\") names several methods: give them other names");
        }
        Method method = found.getFirst();
        Class<?>[] parameters = method.getParameterTypes();
        boolean takesSender = parameters.length >= 1;
        boolean takesInput = parameters.length == 2;
        if (parameters.length > 2 || (takesSender && !parameters[0].isAssignableFrom(senderType))
                || (takesInput && !String.class.equals(parameters[1]))) {
            throw AnnotationError.of(path, command, argument, AnnotationError.describe(method)
                    + " takes (" + senderType.getSimpleName() + ", String), (" + senderType.getSimpleName() + ") or nothing");
        }
        boolean strings = returnsListOf(method, String.class);
        if (!strings && !returnsListOf(method, Suggestion.class)) {
            throw AnnotationError.of(path, command, argument, AnnotationError.describe(method)
                    + " returns a List<String> or a List<Suggestion>");
        }
        MethodInvoker invoker = MethodInvoker.of(method, instance, path);
        return (sender, input) -> {
            Object[] arguments = takesInput ? new Object[]{sender, input} : takesSender ? new Object[]{sender} : new Object[0];
            List<?> values;
            try {
                values = (List<?>) invoker.invoke(arguments);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException("The suggestions of '" + argument + "' failed", e);
            }
            if (values == null) {
                return List.of();
            }
            return strings ? values.stream().map(value -> Suggestion.of((String) value)).toList()
                    : values.stream().map(Suggestion.class::cast).toList();
        };
    }

    private static boolean returnsListOf(Method method, Class<?> element) {
        Type type = method.getGenericReturnType();
        return type instanceof ParameterizedType parameterized && List.class.equals(parameterized.getRawType())
                && element.equals(parameterized.getActualTypeArguments()[0]);
    }
}
