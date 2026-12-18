package fr.traqueur.commands.annotations.internal;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.suggestion.SuggestionProvider;

import java.util.List;
import java.util.Map;

/**
 * What a method needs from a run: the sender type it narrows to, its arguments, their suggestions, and where each
 * Java parameter takes its value.
 *
 * @param senderType  the sender type the first parameter asks for, or {@code null} for the platform's
 * @param parameters  the arguments of the command, in order
 * @param suggestions the suggestions of the arguments, by name
 * @param values      the value of each Java parameter, in order
 * @param <S>         the type of the sender
 */
record Binding<S>(Class<? extends S> senderType, List<Parameter<?>> parameters,
                  Map<String, SuggestionProvider<S>> suggestions, List<Value<S>> values) {

    /** Where a Java parameter takes its value. */
    @FunctionalInterface
    interface Value<S> {
        Object from(CommandContext<S> context) throws Exception;
    }

    Object[] arguments(CommandContext<S> context) throws Exception {
        Object[] arguments = new Object[values.size()];
        for (int i = 0; i < arguments.length; i++) {
            arguments[i] = values.get(i).from(context);
        }
        return arguments;
    }
}
