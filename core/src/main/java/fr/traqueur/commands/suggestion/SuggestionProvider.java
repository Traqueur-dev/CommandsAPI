package fr.traqueur.commands.suggestion;

import java.util.List;

/**
 * Proposes values for an argument while the sender types it.
 * <p>
 * A provider may return every candidate: the library keeps those that start with what the sender typed,
 * ignoring case.
 * </p>
 *
 * @param <S> the type of the sender
 */
@FunctionalInterface
public interface SuggestionProvider<S> {

    /**
     * Returns the values to propose.
     *
     * @param sender the sender who types the command
     * @param input  what the sender typed for this argument so far, possibly empty
     * @return the suggestions, never {@code null}
     */
    List<Suggestion> suggest(S sender, String input);

    /**
     * Creates a provider that proposes fixed values.
     *
     * @param values the values
     * @param <S>    the type of the sender
     * @return the provider
     */
    static <S> SuggestionProvider<S> of(String... values) {
        List<Suggestion> suggestions = java.util.Arrays.stream(values).map(Suggestion::of).toList();
        return (sender, input) -> suggestions;
    }
}
