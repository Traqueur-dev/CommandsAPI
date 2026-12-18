package fr.traqueur.commands.internal.argument;

import fr.traqueur.commands.argument.ArgumentShape;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;

/** Text: one word, or the rest of the input. */
public record StringType<S>(boolean greedy) implements ArgumentType<S, String> {

    @Override
    public Class<String> valueType() {
        return String.class;
    }

    @Override
    public ParseResult<String> parse(S sender, String input) {
        return ParseResult.success(input);
    }

    @Override
    public ArgumentShape shape() {
        return greedy ? ArgumentShape.greedy() : ArgumentShape.word();
    }
}
