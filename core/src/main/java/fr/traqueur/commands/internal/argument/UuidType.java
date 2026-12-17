package fr.traqueur.commands.internal.argument;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.message.MessageKeys;

import java.util.UUID;
import java.util.regex.Pattern;

/** A UUID in its canonical form, {@code 8-4-4-4-12} hexadecimal digits. */
public final class UuidType<S> implements ArgumentType<S, UUID> {

    // UUID.fromString accepts shortened groups ("1-1-1-1-1"): only the canonical form is a UUID here
    private static final Pattern CANONICAL =
            Pattern.compile("\\p{XDigit}{8}-\\p{XDigit}{4}-\\p{XDigit}{4}-\\p{XDigit}{4}-\\p{XDigit}{12}");

    @Override
    public Class<UUID> valueType() {
        return UUID.class;
    }

    @Override
    public ParseResult<UUID> parse(S sender, String input) {
        String value = input.trim();
        if (!CANONICAL.matcher(value).matches()) {
            return ParseResult.failure(MessageKeys.ARGUMENT_UUID_INVALID, input);
        }
        return ParseResult.success(UUID.fromString(value));
    }
}
