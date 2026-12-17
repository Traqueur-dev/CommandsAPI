package fr.traqueur.commands.metadata;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * An immutable set of values, each one under a {@link MetadataKey}.
 * <p>
 * {@link #with(MetadataKey, Object)} returns a new instance: a metadata set never changes once created.
 * </p>
 */
public final class Metadata {

    private static final Metadata EMPTY = new Metadata(Map.of());

    private final Map<MetadataKey<?>, Object> values;

    private Metadata(Map<MetadataKey<?>, Object> values) {
        this.values = values;
    }

    /**
     * Returns the metadata set without any value.
     *
     * @return the empty set
     */
    public static Metadata empty() {
        return EMPTY;
    }

    /**
     * Returns the value under a key.
     *
     * @param key the key
     * @param <V> the type of the value
     * @return the value, or empty if there is none under this key
     */
    public <V> Optional<V> get(MetadataKey<V> key) {
        Objects.requireNonNull(key, "key");
        return Optional.ofNullable(values.get(key)).map(key.type()::cast);
    }

    /**
     * Returns the value under a key, or a fallback.
     *
     * @param key      the key
     * @param fallback the value to return if there is none under this key
     * @param <V>      the type of the value
     * @return the value, or the fallback
     */
    public <V> V getOrDefault(MetadataKey<V> key, V fallback) {
        return get(key).orElse(fallback);
    }

    /**
     * Tells whether there is a value under a key.
     *
     * @param key the key
     * @return {@code true} if there is a value under this key
     */
    public boolean has(MetadataKey<?> key) {
        return values.containsKey(key);
    }

    /**
     * Returns the keys that have a value, in the order they were added.
     *
     * @return the keys
     */
    public Set<MetadataKey<?>> keys() {
        return values.keySet();
    }

    /**
     * Returns a copy of this set with a value under a key, replacing the previous value if there was one.
     *
     * @param key   the key
     * @param value the value
     * @param <V>   the type of the value
     * @return the new set
     * @throws ClassCastException if the value is not of the type of the key
     */
    public <V> Metadata with(MetadataKey<V> key, V value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        Map<MetadataKey<?>, Object> copy = new LinkedHashMap<>(values);
        copy.put(key, key.type().cast(value));
        return new Metadata(Collections.unmodifiableMap(copy));
    }

    /**
     * Tells whether this set has no value.
     *
     * @return {@code true} if there is no value
     */
    public boolean isEmpty() {
        return values.isEmpty();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Metadata metadata && metadata.values.equals(values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }

    @Override
    public String toString() {
        return "Metadata" + values;
    }
}
