package fr.traqueur.commands.message;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Gives the text of each message, per language.
 * <p>
 * A text is a template whose placeholders are written {@code {name}}, such as
 * {@code "{input} is too large: the maximum is {max}."}. A source may know only some keys: the library asks the
 * plugin's source first, then the addons' sources, then the platform's, then
 * {@link #defaults() the English texts of the core}.
 * </p>
 */
@FunctionalInterface
public interface MessageSource {

    /**
     * Returns the text of a message.
     *
     * @param key    the key of the message
     * @param locale the language of the sender, {@link Locale#ROOT} when the platform does not know it
     * @return the template, or empty if this source does not know the key
     */
    Optional<String> text(MessageKey key, Locale locale);

    /**
     * Returns the English texts of the core, without color codes.
     *
     * @return the source
     */
    static MessageSource defaults() {
        return of(DefaultTexts.TEXTS);
    }

    /**
     * Returns a source of fixed texts, the same for every language.
     *
     * @param texts the templates by key identifier, such as {@code "command.no-permission"}
     * @return the source
     */
    static MessageSource of(Map<String, String> texts) {
        Map<String, String> copy = Map.copyOf(texts);
        return (key, locale) -> Optional.ofNullable(copy.get(key.id()));
    }

    /**
     * Returns a source that asks this one first, then another for the keys this one does not know.
     *
     * @param fallback the source asked next
     * @return the combined source
     */
    default MessageSource orElse(MessageSource fallback) {
        Objects.requireNonNull(fallback, "fallback");
        return (key, locale) -> text(key, locale).or(() -> fallback.text(key, locale));
    }
}
