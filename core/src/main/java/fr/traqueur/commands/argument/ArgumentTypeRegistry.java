package fr.traqueur.commands.argument;

import fr.traqueur.commands.internal.argument.DefaultArgumentTypeRegistry;

import java.util.Optional;

/**
 * The argument types known by class, used for the parameters declared with a class instead of an
 * argument type.
 * <p>
 * Primitive classes resolve to their wrapper ({@code int.class} as {@code Integer.class}), and an enum without
 * a registered type resolves to {@link ArgumentTypes#enumeration(Class)}. The platform and the addons add
 * their own types, such as {@code Player} or {@code World}. The registry is safe to use from any thread.
 * </p>
 *
 * @param <S> the type of the sender
 */
public interface ArgumentTypeRegistry<S> {

    /**
     * Creates a registry with the types of the core: {@code String} (one word), {@code Integer},
     * {@code Long}, {@code Double}, {@code Float}, {@code Boolean}, {@code UUID} and {@code Duration}, and
     * every enum.
     *
     * @param <S> the type of the sender
     * @return a new registry
     */
    static <S> ArgumentTypeRegistry<S> withDefaults() {
        return new DefaultArgumentTypeRegistry<>();
    }

    /**
     * Registers the argument type of a class, replacing the previous one if there was one.
     *
     * @param type         the class of the values
     * @param argumentType the argument type that produces them
     * @param <T>          the type of the values
     * @throws IllegalArgumentException if the class is primitive: register its wrapper
     */
    <T> void register(Class<T> type, ArgumentType<S, ? extends T> argumentType);

    /**
     * Finds the argument type of a class.
     *
     * @param type the class of the values
     * @param <T>  the type of the values
     * @return the argument type, or empty if no type is known for this class
     */
    <T> Optional<ArgumentType<S, ? extends T>> find(Class<T> type);

    /**
     * Tells whether a type is known for a class.
     *
     * @param type the class of the values
     * @return {@code true} if {@link #find(Class)} would find a type
     */
    default boolean supports(Class<?> type) {
        return find(type).isPresent();
    }
}
