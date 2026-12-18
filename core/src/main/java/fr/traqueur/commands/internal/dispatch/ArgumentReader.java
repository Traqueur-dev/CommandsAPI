package fr.traqueur.commands.internal.dispatch;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.description.UsageFormatter;
import fr.traqueur.commands.failure.CommandFailure;
import fr.traqueur.commands.internal.registry.BoundCommand;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.spi.PlatformLogger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Turns the words or the named values of an input into the values of the parameters. */
final class ArgumentReader<S> {

    private final PlatformLogger logger;

    ArgumentReader(PlatformLogger logger) {
        this.logger = logger;
    }

    /** The values by parameter name, or the failure that stopped the reading. */
    sealed interface Reading {
        record Values(Map<String, Object> values) implements Reading {
        }

        record Failed(CommandFailure failure) implements Reading {
        }
    }

    Reading read(S sender, Route<S> route) {
        BoundCommand<S> command = route.target();
        List<Parameter<?>> parameters = command.node().parameters();
        List<String> words = route.remaining();
        Map<String, Object> values = new HashMap<>();
        int position = 0;
        for (Parameter<?> parameter : parameters) {
            if (position >= words.size()) {
                if (parameter.isOptional()) {
                    continue;
                }
                return usage(route);
            }
            String text = parameter.isGreedy()
                    ? String.join(" ", words.subList(position, words.size()))
                    : words.get(position);
            position = parameter.isGreedy() ? words.size() : position + 1;
            Reading parsed = parse(sender, command, parameter, text, values);
            if (parsed instanceof Reading.Failed) {
                return parsed;
            }
        }
        return position < words.size() ? usage(route) : new Reading.Values(values);
    }

    Reading read(S sender, Route<S> route, Map<String, Object> named) {
        BoundCommand<S> command = route.target();
        // A value the command has no parameter for, as from a host that still knows an older version of it
        for (String name : named.keySet()) {
            if (command.node().parameter(name).isEmpty()) {
                return usage(route);
            }
        }
        Map<String, Object> values = new HashMap<>();
        for (Parameter<?> parameter : command.node().parameters()) {
            Object value = named.get(parameter.name());
            if (value == null) {
                if (parameter.isOptional()) {
                    continue;
                }
                return usage(route);
            }
            if (value instanceof String text) {
                Reading parsed = parse(sender, command, parameter, text, values);
                if (parsed instanceof Reading.Failed) {
                    return parsed;
                }
            } else if (command.type(parameter).valueType().isInstance(value)) {
                values.put(parameter.name(), value);
            } else {
                throw new IllegalArgumentException("The value of '" + parameter.name() + "' is a "
                        + value.getClass().getName() + ", not a " + command.type(parameter).valueType().getName());
            }
        }
        return new Reading.Values(values);
    }

    private Reading parse(S sender, BoundCommand<S> command, Parameter<?> parameter, String text,
                          Map<String, Object> values) {
        ArgumentType<S, ?> type = command.type(parameter);
        ParseResult<?> result;
        try {
            result = type.parse(sender, text);
        } catch (RuntimeException e) {
            logger.error("The argument type of '" + parameter.name() + "' in the command '" + command.node().name()
                    + "' threw an exception on '" + text + "': it should return a failure", e);
            return new Reading.Failed(invalid(command.node(), parameter, text,
                    ParseResult.failure(MessageKeys.ARGUMENT_INVALID, text)));
        }
        return switch (result) {
            case ParseResult.Success<?> success -> {
                values.put(parameter.name(), success.value());
                yield new Reading.Values(values);
            }
            case ParseResult.Failure<?> failure -> new Reading.Failed(invalid(command.node(), parameter, text, failure));
        };
    }

    private static CommandFailure invalid(CommandNode<?> node, Parameter<?> parameter, String text, ParseResult<?> failure) {
        return new CommandFailure.InvalidArgument(node, parameter, text, ((ParseResult.Failure<?>) failure).reason());
    }

    private static <S> Reading usage(Route<S> route) {
        return new Reading.Failed(new CommandFailure.Usage(route.target().node(),
                UsageFormatter.usage(route.path(), route.target().node())));
    }
}
