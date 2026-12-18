package fr.traqueur.commands.message;

import java.util.Map;
import java.util.Objects;

/**
 * Identifies a message the library or an addon can send, such as {@code "argument.integer.invalid"}.
 * <p>
 * A key carries no text: the text comes from a message source, per language, so that a plugin can
 * translate or restyle every message. {@link #with(String, Object)} gives the values that fill the
 * placeholders of the text. Two keys are equal when their identifiers are equal.
 * </p>
 */
public final class MessageKey {

    private final String id;

    private MessageKey(String id) {
        this.id = id;
    }

    /**
     * Creates a key.
     *
     * @param id the identifier, prefixed by its owner for the keys of a platform or an addon
     * @return the key
     * @throws IllegalArgumentException if the identifier is blank or contains a whitespace
     */
    public static MessageKey of(String id) {
        Objects.requireNonNull(id, "id");
        if (id.isBlank() || id.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Invalid message key: '" + id + "'");
        }
        return new MessageKey(id);
    }

    /**
     * Returns the identifier of the key.
     *
     * @return the identifier
     */
    public String id() {
        return id;
    }

    /**
     * Returns the message of this key without any value.
     *
     * @return the message
     */
    public Message message() {
        return new Message(this, Map.of());
    }

    /**
     * Returns the message of this key with one value.
     *
     * @param name  the name of the placeholder
     * @param value the value, turned into text with {@link String#valueOf(Object)}
     * @return the message
     */
    public Message with(String name, Object value) {
        return message().with(name, value);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof MessageKey key && key.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id;
    }
}
