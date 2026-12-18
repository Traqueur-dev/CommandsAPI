package fr.traqueur.commands.internal.argument;

import fr.traqueur.commands.argument.ArgumentShape;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** A constant of an enum, by name, ignoring case; proposed in lower case. */
public final class EnumType<S, E extends Enum<E>> implements ArgumentType<S, E> {

    private final Class<E> type;
    private final List<String> names;
    private final List<Suggestion> suggestions;

    public EnumType(Class<E> type) {
        this.type = type;
        this.names = Arrays.stream(type.getEnumConstants())
                .map(constant -> constant.name().toLowerCase(Locale.ROOT))
                .toList();
        if (names.isEmpty()) {
            throw new IllegalArgumentException(type.getName() + " has no constant");
        }
        this.suggestions = names.stream().map(Suggestion::of).toList();
    }

    @Override
    public Class<E> valueType() {
        return type;
    }

    @Override
    public ParseResult<E> parse(S sender, String input) {
        String value = input.trim();
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equalsIgnoreCase(value)) {
                return ParseResult.success(constant);
            }
        }
        return ParseResult.failure(MessageKeys.ARGUMENT_CHOICE_INVALID.with("input", input)
                .with("choices", String.join(", ", names)));
    }

    @Override
    public List<Suggestion> suggest(S sender, String input) {
        return suggestions;
    }

    @Override
    public ArgumentShape shape() {
        return ArgumentShape.choice(names);
    }
}
