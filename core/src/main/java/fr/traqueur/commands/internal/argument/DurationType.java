package fr.traqueur.commands.internal.argument;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.message.MessageKeys;

import java.time.Duration;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A duration written as numbers followed by units, such as {@code 1h30m} or {@code 2d}: {@code w} (weeks),
 * {@code d}, {@code h}, {@code m}, {@code s} and {@code ms}.
 */
public final class DurationType<S> implements ArgumentType<S, Duration> {

    private static final Pattern WHOLE = Pattern.compile("(?:\\d+(?:ms|[wdhms]))+");
    private static final Pattern PART = Pattern.compile("(\\d+)(ms|[wdhms])");

    @Override
    public Class<Duration> valueType() {
        return Duration.class;
    }

    @Override
    public ParseResult<Duration> parse(S sender, String input) {
        String value = input.trim().toLowerCase(Locale.ROOT);
        if (!WHOLE.matcher(value).matches()) {
            return ParseResult.failure(MessageKeys.ARGUMENT_DURATION_INVALID, input);
        }
        try {
            Duration total = Duration.ZERO;
            Matcher part = PART.matcher(value);
            while (part.find()) {
                long amount = Long.parseLong(part.group(1));
                total = total.plus(switch (part.group(2)) {
                    case "w" -> Duration.ofDays(Math.multiplyExact(amount, 7));
                    case "d" -> Duration.ofDays(amount);
                    case "h" -> Duration.ofHours(amount);
                    case "m" -> Duration.ofMinutes(amount);
                    case "s" -> Duration.ofSeconds(amount);
                    default -> Duration.ofMillis(amount);
                });
            }
            return ParseResult.success(total);
        } catch (ArithmeticException | NumberFormatException e) {
            return ParseResult.failure(MessageKeys.ARGUMENT_DURATION_INVALID, input);
        }
    }
}
