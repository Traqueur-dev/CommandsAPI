package fr.traqueur.commands.spi;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * What a platform can do for the addons, by type of capability.
 * <p>
 * The interface of a capability belongs to the addon that needs it, such as {@code BrigadierBridge} in
 * addon-brigadier. A platform provides it by class name, with a factory called only when an addon asks for
 * it: the addon's classes are therefore never loaded when the addon is not on the classpath.
 * </p>
 */
public final class Capabilities {

    private static final Capabilities NONE = new Capabilities(Map.of());

    private final Map<String, Supplier<?>> factories;
    private final Map<String, Object> created = new java.util.concurrent.ConcurrentHashMap<>();

    private Capabilities(Map<String, Supplier<?>> factories) {
        this.factories = factories;
    }

    /**
     * Returns the capabilities of a platform that provides none.
     *
     * @return no capability
     */
    public static Capabilities none() {
        return NONE;
    }

    /**
     * Starts building the capabilities of a platform.
     *
     * @return the builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns a capability, created the first time it is asked for.
     *
     * @param type the interface of the capability
     * @param <C>  the type of the capability
     * @return the capability, or empty if the platform does not provide it
     * @throws IllegalStateException if the factory of the platform returns an object of another type
     */
    public <C> Optional<C> get(Class<C> type) {
        Objects.requireNonNull(type, "type");
        Supplier<?> factory = factories.get(type.getName());
        if (factory == null) {
            return Optional.empty();
        }
        Object capability = created.computeIfAbsent(type.getName(), name -> factory.get());
        if (!type.isInstance(capability)) {
            throw new IllegalStateException("The capability " + type.getName() + " is provided by a "
                    + capability.getClass().getName() + ", which does not implement it");
        }
        return Optional.of(type.cast(capability));
    }

    /**
     * Tells whether the platform provides a capability, without creating it.
     *
     * @param type the interface of the capability
     * @return {@code true} if it is provided
     */
    public boolean has(Class<?> type) {
        return factories.containsKey(type.getName());
    }

    /**
     * Builds the capabilities of a platform.
     */
    public static final class Builder {

        private final Map<String, Supplier<?>> factories = new LinkedHashMap<>();

        private Builder() {
        }

        /**
         * Provides a capability by the name of its interface, so that the interface is not loaded here.
         *
         * @param type    the fully qualified name of the interface, such as
         *                {@code "fr.traqueur.commands.brigadier.BrigadierBridge"}
         * @param factory creates the capability the first time an addon asks for it
         * @return this builder
         */
        public Builder provide(String type, Supplier<?> factory) {
            factories.put(Objects.requireNonNull(type, "type"), Objects.requireNonNull(factory, "factory"));
            return this;
        }

        /**
         * Provides a capability whose interface is already loaded.
         *
         * @param type    the interface
         * @param factory creates the capability the first time an addon asks for it
         * @param <C>     the type of the capability
         * @return this builder
         */
        public <C> Builder provide(Class<C> type, Supplier<? extends C> factory) {
            return provide(type.getName(), factory);
        }

        /**
         * Builds the capabilities.
         *
         * @return the capabilities
         */
        public Capabilities build() {
            return new Capabilities(Map.copyOf(factories));
        }
    }
}
