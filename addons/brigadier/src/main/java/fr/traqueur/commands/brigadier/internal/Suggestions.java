package fr.traqueur.commands.brigadier.internal;

import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import fr.traqueur.commands.suggestion.Suggestion;

import java.util.List;

/** Puts the library's suggestions into a Brigadier builder, with their tooltips. */
final class Suggestions {

    private Suggestions() {
    }

    static SuggestionsBuilder fill(SuggestionsBuilder builder, List<Suggestion> suggestions) {
        for (Suggestion suggestion : suggestions) {
            suggestion.tooltip().ifPresentOrElse(
                    tooltip -> builder.suggest(suggestion.text(), new LiteralMessage(tooltip)),
                    () -> builder.suggest(suggestion.text()));
        }
        return builder;
    }
}
