package fr.traqueur.commands.internal.argument;

import fr.traqueur.commands.argument.ArgumentShape;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;

import java.util.List;

/** One value of a fixed list, ignoring case; produces the value as declared. */
public final class ChoiceType<S> implements ArgumentType<S, String> {

    private final List<String> values;
    private final List<Suggestion> suggestions;

    public ChoiceType(List<String> values) {
        this.values = List.copyOf(values);
        if (this.values.isEmpty()) {
            throw new IllegalArgumentException("A choice needs at least one value");
        }
        this.suggestions = this.values.stream().map(Suggestion::of).toList();
    }

    @Override
    public Class<String> valueType() {
        return String.class;
    }

    @Override
    public ParseResult<String> parse(S sender, String input) {
        String value = input.trim();
        for (String candidate : values) {
            if (candidate.equalsIgnoreCase(value)) {
                return ParseResult.success(candidate);
            }
        }
        return ParseResult.failure(MessageKeys.ARGUMENT_CHOICE_INVALID.with("input", input)
                .with("choices", String.join(", ", values)));
    }

    @Override
    public List<Suggestion> suggest(S sender, String input) {
        return suggestions;
    }

    @Override
    public ArgumentShape shape() {
        return ArgumentShape.choice(values);
    }
}
