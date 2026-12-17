package fr.traqueur.commands.internal.argument;

import fr.traqueur.commands.argument.ArgumentShape;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.message.MessageKeys;

import java.util.function.DoubleFunction;

/** A finite decimal number between two bounds, produced as a {@code Double} or a {@code Float}. */
public final class DecimalType<S, T extends Number> implements ArgumentType<S, T> {

    private final Class<T> type;
    private final double min;
    private final double max;
    private final DoubleFunction<T> convert;

    public DecimalType(Class<T> type, double min, double max, DoubleFunction<T> convert) {
        if (Double.isNaN(min) || Double.isNaN(max) || min > max) {
            throw new IllegalArgumentException("Invalid range [" + min + ", " + max + "]");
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
        double value;
        try {
            value = Double.parseDouble(input.trim());
        } catch (NumberFormatException e) {
            return ParseResult.failure(MessageKeys.ARGUMENT_DECIMAL_INVALID, input);
        }
        if (!Double.isFinite(value)) {
            return ParseResult.failure(MessageKeys.ARGUMENT_DECIMAL_INVALID, input);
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
        return ArgumentShape.decimal(min, max);
    }
}
