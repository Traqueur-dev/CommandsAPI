package fr.traqueur.commands.argument;

import fr.traqueur.commands.suggestion.Suggestion;

import java.util.List;

/**
 * Turns the text of an argument into a value, proposes values, and describes its shape.
 * <p>
 * An argument type never returns {@code null} and should not throw: a wrong input is a
 * {@link ParseResult#failure failure} with a message for the sender. An exception is still caught by the
 * library and reported as an invalid argument.
 * </p>
 *
 * @param <S> the type of the sender
 * @param <T> the type of the value
 */
public interface ArgumentType<S, T> {

    /**
     * Returns the type of the values this argument type produces.
     *
     * @return the type of the value
     */
    Class<T> valueType();

    /**
     * Parses the text of an argument.
     *
     * @param sender the sender of the command
     * @param input  the text of the argument: one word, or the rest of the input for a greedy argument
     * @return the value, or the reason why the input is not valid
     */
    ParseResult<T> parse(S sender, String input);

    /**
     * Proposes values while the sender types the argument.
     * <p>
     * This method may return every candidate: the library keeps those that start with the input, ignoring case.
     * </p>
     *
     * @param sender the sender who types the command
     * @param input  what the sender typed for this argument so far, possibly empty
     * @return the suggestions, none by default
     */
    default List<Suggestion> suggest(S sender, String input) {
        return List.of();
    }

    /**
     * Describes what the argument looks like, for the platforms that build a typed tree or a schema.
     *
     * @return the shape, {@link ArgumentShape#word() one word} by default
     */
    default ArgumentShape shape() {
        return ArgumentShape.word();
    }
}
