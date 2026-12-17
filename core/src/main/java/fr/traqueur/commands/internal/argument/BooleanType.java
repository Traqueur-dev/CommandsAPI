package fr.traqueur.commands.internal.argument;

import fr.traqueur.commands.argument.ArgumentShape;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;

import java.util.List;

/** {@code true} or {@code false}, ignoring case. */
public final class BooleanType<S> implements ArgumentType<S, Boolean> {

    private static final List<Suggestion> SUGGESTIONS = List.of(Suggestion.of("true"), Suggestion.of("false"));

    @Override
    public Class<Boolean> valueType() {
        return Boolean.class;
    }

    @Override
    public ParseResult<Boolean> parse(S sender, String input) {
        String value = input.trim();
        if (value.equalsIgnoreCase("true")) {
            return ParseResult.success(true);
        }
        if (value.equalsIgnoreCase("false")) {
            return ParseResult.success(false);
        }
        return ParseResult.failure(MessageKeys.ARGUMENT_BOOLEAN_INVALID, input);
    }

    @Override
    public List<Suggestion> suggest(S sender, String input) {
        return SUGGESTIONS;
    }

    @Override
    public ArgumentShape shape() {
        return ArgumentShape.bool();
    }
}
