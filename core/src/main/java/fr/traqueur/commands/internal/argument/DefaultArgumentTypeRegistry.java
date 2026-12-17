package fr.traqueur.commands.internal.argument;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.argument.ArgumentTypes;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** A registry backed by a concurrent map, with the types of the core. */
public final class DefaultArgumentTypeRegistry<S> implements ArgumentTypeRegistry<S> {

    private static final Map<Class<?>, Class<?>> WRAPPERS = Map.of(
            int.class, Integer.class, long.class, Long.class, double.class, Double.class,
            float.class, Float.class, boolean.class, Boolean.class, short.class, Short.class,
            byte.class, Byte.class, char.class, Character.class);

    private final Map<Class<?>, ArgumentType<S, ?>> types = new ConcurrentHashMap<>();

    public DefaultArgumentTypeRegistry() {
        types.put(String.class, ArgumentTypes.<S>word());
        types.put(Integer.class, ArgumentTypes.<S>integer());
        types.put(Long.class, ArgumentTypes.<S>longNumber());
        types.put(Double.class, ArgumentTypes.<S>decimal());
        types.put(Float.class, ArgumentTypes.<S>floatNumber());
        types.put(Boolean.class, ArgumentTypes.<S>bool());
        types.put(UUID.class, ArgumentTypes.<S>uuid());
        types.put(Duration.class, ArgumentTypes.<S>duration());
    }

    @Override
    public <T> void register(Class<T> type, ArgumentType<S, ? extends T> argumentType) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(argumentType, "argumentType");
        if (type.isPrimitive()) {
            throw new IllegalArgumentException("Register " + WRAPPERS.get(type).getSimpleName()
                    + " instead of " + type + ": primitive classes resolve to their wrapper");
        }
        types.put(type, argumentType);
    }

    @Override
    @SuppressWarnings("unchecked") // each class is registered with a type of its values
    public <T> Optional<ArgumentType<S, ? extends T>> find(Class<T> type) {
        Objects.requireNonNull(type, "type");
        Class<?> key = WRAPPERS.getOrDefault(type, type);
        ArgumentType<S, ?> found = types.get(key);
        if (found == null && key.isEnum()) {
            found = types.computeIfAbsent(key, DefaultArgumentTypeRegistry::enumType);
        }
        return Optional.ofNullable((ArgumentType<S, ? extends T>) found);
    }

    @SuppressWarnings({"unchecked", "rawtypes"}) // the class is an enum, checked by the caller
    private static <S> ArgumentType<S, ?> enumType(Class<?> type) {
        return new EnumType(type);
    }
}
