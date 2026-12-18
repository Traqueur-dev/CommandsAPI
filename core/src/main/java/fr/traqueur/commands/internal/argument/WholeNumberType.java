package fr.traqueur.commands.internal.argument;

import fr.traqueur.commands.argument.ArgumentShape;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.message.MessageKeys;

import java.util.function.LongFunction;

/** A whole number between two bounds, produced as an {@code Integer}, a {@code Long}, a {@code Short}... */
public final class WholeNumberType<S, T extends Number> implements ArgumentType<S, T> {

    private final Class<T> type;
    private final long min;
    private final long max;
    private final LongFunction<T> convert;

    public WholeNumberType(Class<T> type, long min, long max, LongFunction<T> convert) {
        if (min > max) {
            throw new IllegalArgumentException("min " + min + " is greater than max " + max);
        }
        this.type = type;
        this.min = min;
        this.max = max;
        this.convert = convert;
    }

    @Override
    public Class<T> valueType() {
        return type;
    }

    @Override
    public ParseResult<T> parse(S sender, String input) {
        long value;
        try {
            value = Long.parseLong(input.trim());
        } catch (NumberFormatException e) {
            return ParseResult.failure(MessageKeys.ARGUMENT_INTEGER_INVALID, input);
        }
        if (value < min) {
            return ParseResult.failure(MessageKeys.ARGUMENT_NUMBER_TOO_SMALL.with("input", input).with("min", min));
        }
        if (value > max) {
            return ParseResult.failure(MessageKeys.ARGUMENT_NUMBER_TOO_LARGE.with("input", input).with("max", max));
        }
        return ParseResult.success(convert.apply(value));
    }

    @Override
    public ArgumentShape shape() {
        return ArgumentShape.integer(min, max);
    }
}
