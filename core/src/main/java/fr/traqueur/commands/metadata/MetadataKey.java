package fr.traqueur.commands.metadata;

import java.util.Objects;

/**
 * Identifies one piece of information attached to a command or to a parameter, with the type of its value.
 * <p>
 * A platform or an addon declares its own keys, so that it can attach information the core does not know
 * about: the description of a Discord option, a help category, a cooldown. Two keys are equal when their
 * identifiers are equal: give each key an identifier prefixed by its owner, such as {@code "discord.nsfw"}.
 * </p>
 *
 * @param <V> the type of the value
 */
public final class MetadataKey<V> {

    private final String id;
    private final Class<V> type;

    private MetadataKey(String id, Class<V> type) {
        this.id = id;
        this.type = type;
    }

    /**
     * Creates a key.
     *
     * @param id   the identifier of the key, unique among all keys
     * @param type the type of the value
     * @param <V>  the type of the value
     * @return the key
     * @throws IllegalArgumentException if the identifier is blank
     */
    public static <V> MetadataKey<V> of(String id, Class<V> type) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        if (id.isBlank()) {
            throw new IllegalArgumentException("A metadata key needs an identifier");
        }
        return new MetadataKey<>(id, type);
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
     * Returns the type of the value.
     *
     * @return the type of the value
     */
    public Class<V> type() {
        return type;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof MetadataKey<?> key && key.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "MetadataKey[" + id + "]";
    }
}
