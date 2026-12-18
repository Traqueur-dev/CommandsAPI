package fr.traqueur.commands.message;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A message to send: its key and the values of its placeholders.
 *
 * @param key    the key of the message
 * @param values the values of the placeholders, by name
 */
public record Message(MessageKey key, Map<String, String> values) {

    /**
     * Creates a message.
     *
     * @param key    the key of the message
     * @param values the values of the placeholders, by name
     */
    public Message {
        Objects.requireNonNull(key, "key");
        values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    /**
     * Returns a copy of this message with one more value, replacing the value of the same name if there was one.
     *
     * @param name  the name of the placeholder
     * @param value the value, turned into text with {@link String#valueOf(Object)}
     * @return the new message
     */
    public Message with(String name, Object value) {
        Objects.requireNonNull(name, "name");
        Map<String, String> copy = new LinkedHashMap<>(values);
        copy.put(name, String.valueOf(value));
        return new Message(key, copy);
    }
}
