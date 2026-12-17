package fr.traqueur.commands.annotations.internal;

import fr.traqueur.commands.annotations.Arg;
import fr.traqueur.commands.annotations.Default;
import fr.traqueur.commands.annotations.Greedy;
import fr.traqueur.commands.annotations.ParameterInjector;
import fr.traqueur.commands.annotations.Range;
import fr.traqueur.commands.annotations.Suggest;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.suggestion.SuggestionProvider;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Turns the Java parameters of a method into the sender, the arguments of the command and the injected values.
 *
 * @param <S> the type of the sender
 */
final class ParameterBinder<S> {

    private static final Map<Class<?>, Class<?>> WRAPPERS = Map.of(int.class, Integer.class, long.class, Long.class,
            double.class, Double.class, float.class, Float.class, boolean.class, Boolean.class, short.class,
            Short.class, byte.class, Byte.class, char.class, Character.class);

    private final Class<S> senderType;
    private final ArgumentTypeRegistry<S> types;
    private final Map<Class<?>, ParameterInjector<S, ?>> injectors;

    ParameterBinder(Class<S> senderType, ArgumentTypeRegistry<S> types, Map<Class<?>, ParameterInjector<S, ?>> injectors) {
        this.senderType = senderType;
        this.types = types;
        this.injectors = injectors;
    }

    Binding<S> bind(Method method, Object instance, String path) {
        java.lang.reflect.Parameter[] javaParameters = method.getParameters();
        if (javaParameters.length == 0 || CommandContext.class.equals(javaParameters[0].getType())) {
            throw AnnotationError.of(path, method, "the first parameter is the sender, a " + senderType.getSimpleName());
        }
        Class<?> sender = javaParameters[0].getType();
        if (!senderType.isAssignableFrom(sender)) {
            throw AnnotationError.of(path, method, "the first parameter is the sender: a " + sender.getSimpleName()
                    + " is not a " + senderType.getSimpleName());
        }
        Class<? extends S> narrowed = sender.equals(senderType) ? null : sender.asSubclass(senderType);
        Class<?> suggestionSender = narrowed != null ? narrowed : senderType;

        List<Binding.Value<S>> values = new ArrayList<>();
        values.add(CommandContext::sender);
        List<Parameter<?>> parameters = new ArrayList<>();
        Map<String, SuggestionProvider<S>> suggestions = new LinkedHashMap<>();
        Set<String> names = new HashSet<>();
        for (int i = 1; i < javaParameters.length; i++) {
            java.lang.reflect.Parameter javaParameter = javaParameters[i];
            Class<?> type = javaParameter.getType();
            if (CommandContext.class.equals(type)) {
                values.add(context -> context);
                continue;
            }
            ParameterInjector<S, ?> injector = injectors.get(type);
            if (injector != null) {
                values.add(injector::inject);
                continue;
            }
            String name = name(javaParameter, method, path);
            if (!names.add(name)) {
                throw AnnotationError.of(path, method, name, "two arguments have this name");
            }
            Parameter<?> parameter = parameter(javaParameter, name, method, path);
            if (!parameters.isEmpty()) {
                Parameter<?> previous = parameters.getLast();
                if (previous.isGreedy()) {
                    throw AnnotationError.of(path, method, previous.name(), "a @Greedy argument is the last argument");
                }
                if (previous.isOptional() && !parameter.isOptional()) {
                    throw AnnotationError.of(path, method, name, "a required argument cannot follow the optional '"
                            + previous.name() + "'");
                }
            }
            parameters.add(parameter);
            values.add(value(parameter, Optional.class.equals(type)));
            Suggest suggest = javaParameter.getAnnotation(Suggest.class);
            if (suggest != null) {
                suggestions.put(name, SuggestionBinder.bind(suggest.value(), instance, suggestionSender, method, name, path));
            }
        }
        return new Binding<>(narrowed, List.copyOf(parameters), Map.copyOf(suggestions), List.copyOf(values));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <S> Binding.Value<S> value(Parameter<?> parameter, boolean optional) {
        if (!optional) {
            return context -> context.get(parameter);
        }
        if (parameter.defaultValue().isPresent()) {
            return context -> Optional.of(context.get(parameter));
        }
        return context -> context.find((Parameter) parameter);
    }

    private static String name(java.lang.reflect.Parameter javaParameter, Method method, String path) {
        Arg arg = javaParameter.getAnnotation(Arg.class);
        if (arg != null && !arg.value().isBlank()) {
            return arg.value().trim();
        }
        if (!javaParameter.isNamePresent()) {
            throw AnnotationError.of(path, method, javaParameter.getName(),
                    "the argument has no name: annotate it with @Arg(\"name\"), or compile with -parameters");
        }
        return javaParameter.getName();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Parameter<?> parameter(java.lang.reflect.Parameter javaParameter, String name, Method method, String path) {
        boolean optionalWrapper = Optional.class.equals(javaParameter.getType());
        Class<?> type = wrap(optionalWrapper ? optionalType(javaParameter, method, name, path) : javaParameter.getType());
        boolean greedy = javaParameter.isAnnotationPresent(Greedy.class);
        if (greedy && !String.class.equals(type)) {
            throw AnnotationError.of(path, method, name, "@Greedy is for a String, not a " + type.getSimpleName());
        }
        Range range = javaParameter.getAnnotation(Range.class);
        ArgumentType<S, ?> argumentType = range != null ? ranged(range, type, method, name, path) : registered(type, method, name, path);
        Default defaultText = javaParameter.getAnnotation(Default.class);
        Object defaultValue = defaultText == null ? null : convert(argumentType, defaultText.value(), method, name, path);

        Parameter parameter;
        if (defaultValue != null) {
            parameter = range != null ? Parameter.optional(name, (ArgumentType) argumentType, defaultValue)
                    : Parameter.optional(name, (Class) type, defaultValue);
        } else if (optionalWrapper) {
            parameter = range != null ? Parameter.optional(name, (ArgumentType) argumentType)
                    : Parameter.optional(name, (Class) type);
        } else {
            parameter = range != null ? Parameter.required(name, (ArgumentType) argumentType)
                    : Parameter.required(name, (Class) type);
        }
        if (greedy) {
            parameter = parameter.asGreedy();
        }
        Arg arg = javaParameter.getAnnotation(Arg.class);
        if (arg != null && !arg.description().isBlank()) {
            parameter = parameter.withDescription(arg.description());
        }
        return parameter;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private ArgumentType<S, ?> registered(Class<?> type, Method method, String name, String path) {
        Optional<? extends ArgumentType<S, ?>> found = types.find((Class) type);
        if (found.isEmpty()) {
            throw AnnotationError.of(path, method, name, "no argument type reads a " + type.getSimpleName()
                    + ": register one with CommandManagerBuilder#argumentType");
        }
        return found.get();
    }

    private static Class<?> optionalType(java.lang.reflect.Parameter javaParameter, Method method, String name, String path) {
        Type type = javaParameter.getParameterizedType();
        if (type instanceof ParameterizedType parameterized && parameterized.getActualTypeArguments()[0] instanceof Class<?> value) {
            return value;
        }
        throw AnnotationError.of(path, method, name, "an Optional argument names its type, such as Optional<Integer>");
    }

    private ArgumentType<S, ?> ranged(Range range, Class<?> type, Method method, String name, String path) {
        if (range.min() > range.max()) {
            throw AnnotationError.of(path, method, name, "@Range has a minimum above its maximum");
        }
        if (Double.class.equals(type)) {
            return ArgumentTypes.decimal(range.min(), range.max());
        }
        if (Integer.class.equals(type)) {
            return ArgumentTypes.integer((int) bound(range.min(), Integer.MIN_VALUE, Integer.MAX_VALUE, method, name, path),
                    (int) bound(range.max(), Integer.MIN_VALUE, Integer.MAX_VALUE, method, name, path));
        }
        if (Long.class.equals(type)) {
            return ArgumentTypes.longNumber(bound(range.min(), Long.MIN_VALUE, Long.MAX_VALUE, method, name, path),
                    bound(range.max(), Long.MIN_VALUE, Long.MAX_VALUE, method, name, path));
        }
        throw AnnotationError.of(path, method, name, "@Range is for an int, a long or a double, not a " + type.getSimpleName());
    }

    /** A bound of a whole number: an infinite bound is the limit of the type, a fraction is refused. */
    private static long bound(double value, long min, long max, Method method, String name, String path) {
        if (value == Double.NEGATIVE_INFINITY) {
            return min;
        }
        if (value == Double.POSITIVE_INFINITY) {
            return max;
        }
        if (value != Math.rint(value) || value < min || value > max) {
            throw AnnotationError.of(path, method, name, "@Range bound " + value + " is not a whole number of the type");
        }
        return (long) value;
    }

    private Object convert(ArgumentType<S, ?> type, String text, Method method, String name, String path) {
        ParseResult<?> result;
        try {
            result = type.parse(null, text);
        } catch (RuntimeException e) {
            throw AnnotationError.of(path, method, name, "@Default(\"" + text + "\") cannot be read without a sender: "
                    + e.getMessage());
        }
        if (result instanceof ParseResult.Success<?> success) {
            return success.value();
        }
        throw AnnotationError.of(path, method, name, "@Default(\"" + text + "\") is not a valid "
                + type.valueType().getSimpleName());
    }

    private static Class<?> wrap(Class<?> type) {
        return WRAPPERS.getOrDefault(type, type);
    }
}
