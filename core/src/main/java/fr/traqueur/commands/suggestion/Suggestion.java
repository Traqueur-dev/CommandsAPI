package fr.traqueur.commands.suggestion;

import java.util.Objects;
import java.util.Optional;

/**
 * A value proposed to the sender while they type an argument, with an optional tooltip.
 */
public final class Suggestion {

    private final String text;
    private final String tooltip;

    private Suggestion(String text, String tooltip) {
        this.text = text;
        this.tooltip = tooltip;
    }

    /**
     * Creates a suggestion without tooltip.
     *
     * @param text the proposed value
     * @return the suggestion
     */
    public static Suggestion of(String text) {
        return new Suggestion(Objects.requireNonNull(text, "text"), null);
    }

    /**
     * Creates a suggestion with a tooltip, shown by the platforms that support it.
     *
     * @param text    the proposed value
     * @param tooltip the tooltip
     * @return the suggestion
     */
    public static Suggestion of(String text, String tooltip) {
        return new Suggestion(Objects.requireNonNull(text, "text"), Objects.requireNonNull(tooltip, "tooltip"));
    }

    /**
     * Returns the proposed value.
     *
     * @return the proposed value
     */
    public String text() {
        return text;
    }

    /**
     * Returns the tooltip.
     *
     * @return the tooltip, or empty if there is none
     */
    public Optional<String> tooltip() {
        return Optional.ofNullable(tooltip);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Suggestion suggestion
                && suggestion.text.equals(text)
                && Objects.equals(suggestion.tooltip, tooltip);
    }

    @Override
    public int hashCode() {
        return Objects.hash(text, tooltip);
    }

    @Override
    public String toString() {
        return tooltip == null ? text : text + " (" + tooltip + ")";
    }
}
