package fr.traqueur.commands.command;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.metadata.Metadata;
import fr.traqueur.commands.metadata.MetadataKey;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * An argument of a command: its name, the type of its value, and whether it may be left out.
 * <p>
 * A parameter is immutable: the {@code with...} and {@code as...} methods return a copy. Its value is read
 * from the context with {@link CommandContext#get(Parameter)}, typed, without a cast.
 * </p>
 * <p>
 * The value is produced either by an explicit {@link ArgumentType}, or by the type the registry knows for the
 * class of the parameter. A parameter is parsed as one word, unless it is {@link #isGreedy() greedy}: it then
 * receives the rest of the input, spaces included, and must be the last parameter of its command.
 * </p>
 *
 * @param <T> the type of the value
 */
public final class Parameter<T> {

    private static final Map<Class<?>, Class<?>> WRAPPERS = Map.of(
            int.class, Integer.class, long.class, Long.class, double.class, Double.class,
            float.class, Float.class, boolean.class, Boolean.class, short.class, Short.class,
            byte.class, Byte.class, char.class, Character.class);

    private final String name;
    private final Class<T> type;
    private final ArgumentType<?, ? extends T> argumentType;
    private final boolean optional;
    private final T defaultValue;
    private final boolean greedy;
    private final String description;
    private final Metadata metadata;

    private Parameter(String name, Class<T> type, ArgumentType<?, ? extends T> argumentType, boolean optional,
                      T defaultValue, boolean greedy, String description, Metadata metadata) {
        this.name = Names.check(name, "parameter name");
        this.type = Objects.requireNonNull(type, "type");
        this.argumentType = argumentType;
        this.optional = optional;
        this.defaultValue = defaultValue;
        this.greedy = greedy;
        this.description = Objects.requireNonNull(description, "description");
        this.metadata = metadata;
        if (defaultValue != null && !wrapper(type).isInstance(defaultValue)) {
            throw new IllegalArgumentException("Parameter '" + name + "': the default value " + defaultValue
                    + " is not a " + type.getSimpleName());
        }
    }

    /**
     * Creates a parameter the sender must give, parsed with the type the registry knows for its class.
     *
     * @param name the name of the parameter, one word
     * @param type the class of the value
     * @param <T>  the type of the value
     * @return the parameter
     */
    public static <T> Parameter<T> required(String name, Class<T> type) {
        return new Parameter<>(name, type, null, false, null, false, "", Metadata.empty());
    }

    /**
     * Creates a parameter the sender must give, parsed with an explicit argument type.
     *
     * @param name         the name of the parameter, one word
     * @param argumentType the argument type that parses it
     * @param <T>          the type of the value
     * @return the parameter
     */
    public static <T> Parameter<T> required(String name, ArgumentType<?, T> argumentType) {
        return new Parameter<>(name, argumentType.valueType(), argumentType, false, null, false, "", Metadata.empty());
    }

    /**
     * Creates a parameter the sender may leave out, without default value.
     *
     * @param name the name of the parameter, one word
     * @param type the class of the value
     * @param <T>  the type of the value
     * @return the parameter
     */
    public static <T> Parameter<T> optional(String name, Class<T> type) {
        return new Parameter<>(name, type, null, true, null, false, "", Metadata.empty());
    }

    /**
     * Creates a parameter the sender may leave out, with the value used when they do.
     *
     * @param name         the name of the parameter, one word
     * @param type         the class of the value
     * @param defaultValue the value used when the sender leaves the parameter out
     * @param <T>          the type of the value
     * @return the parameter
     */
    public static <T> Parameter<T> optional(String name, Class<T> type, T defaultValue) {
        Objects.requireNonNull(defaultValue, "defaultValue");
        return new Parameter<>(name, type, null, true, defaultValue, false, "", Metadata.empty());
    }

    /**
     * Creates a parameter the sender may leave out, parsed with an explicit argument type, without default value.
     *
     * @param name         the name of the parameter, one word
     * @param argumentType the argument type that parses it
     * @param <T>          the type of the value
     * @return the parameter
     */
    public static <T> Parameter<T> optional(String name, ArgumentType<?, T> argumentType) {
        return new Parameter<>(name, argumentType.valueType(), argumentType, true, null, false, "", Metadata.empty());
    }

    /**
     * Creates a parameter the sender may leave out, parsed with an explicit argument type, with the value used
     * when they do.
     *
     * @param name         the name of the parameter, one word
     * @param argumentType the argument type that parses it
     * @param defaultValue the value used when the sender leaves the parameter out
     * @param <T>          the type of the value
     * @return the parameter
     */
    public static <T> Parameter<T> optional(String name, ArgumentType<?, T> argumentType, T defaultValue) {
        Objects.requireNonNull(defaultValue, "defaultValue");
        return new Parameter<>(name, argumentType.valueType(), argumentType, true, defaultValue, false, "",
                Metadata.empty());
    }

    private static Class<?> wrapper(Class<?> type) {
        return WRAPPERS.getOrDefault(type, type);
    }

    /**
     * Returns a copy of this parameter that receives the rest of the input, spaces included.
     *
     * @return the greedy parameter
     */
    public Parameter<T> asGreedy() {
        return new Parameter<>(name, type, argumentType, optional, defaultValue, true, description, metadata);
    }

    /**
     * Returns a copy of this parameter with a description, shown by the help and by the platforms that
     * describe their options, such as Discord.
     *
     * @param description the description
     * @return the described parameter
     */
    public Parameter<T> withDescription(String description) {
        return new Parameter<>(name, type, argumentType, optional, defaultValue, greedy, description, metadata);
    }

    /**
     * Returns a copy of this parameter with a metadata value.
     *
     * @param key   the key
     * @param value the value
     * @param <V>   the type of the value
     * @return the new parameter
     */
    public <V> Parameter<T> withMetadata(MetadataKey<V> key, V value) {
        return new Parameter<>(name, type, argumentType, optional, defaultValue, greedy, description,
                metadata.with(key, value));
    }

    /**
     * Returns the name of the parameter.
     *
     * @return the name
     */
    public String name() {
        return name;
    }

    /**
     * Returns the class of the value, as declared: {@code int.class} stays {@code int.class}.
     *
     * @return the class of the value
     */
    public Class<T> type() {
        return type;
    }

    /**
     * Returns the explicit argument type of this parameter.
     *
     * @return the argument type, or empty if the registry resolves it from {@link #type()}
     */
    public Optional<ArgumentType<?, ? extends T>> argumentType() {
        return Optional.ofNullable(argumentType);
    }

    /**
     * Tells whether the sender may leave this parameter out.
     *
     * @return {@code true} for an optional parameter
     */
    public boolean isOptional() {
        return optional;
    }

    /**
     * Returns the value used when the sender leaves this parameter out.
     *
     * @return the default value, or empty if there is none
     */
    public Optional<T> defaultValue() {
        return Optional.ofNullable(defaultValue);
    }

    /**
     * Tells whether this parameter receives the rest of the input.
     *
     * @return {@code true} for a greedy parameter
     */
    public boolean isGreedy() {
        return greedy;
    }

    /**
     * Returns the description of the parameter.
     *
     * @return the description, empty if there is none
     */
    public String description() {
        return description;
    }

    /**
     * Returns the metadata of the parameter.
     *
     * @return the metadata
     */
    public Metadata metadata() {
        return metadata;
    }

    @Override
    public String toString() {
        return (optional ? "[" : "<") + name + ":" + type.getSimpleName() + (greedy ? "..." : "") + (optional ? "]" : ">");
    }
}
