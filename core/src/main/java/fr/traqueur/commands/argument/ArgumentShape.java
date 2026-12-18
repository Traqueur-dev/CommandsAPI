package fr.traqueur.commands.argument;

import java.util.List;
import java.util.Objects;

/**
 * What an argument looks like, independently of any platform.
 * <p>
 * Platforms translate a shape into their own form: Brigadier turns {@link IntegerRange} into a bounded
 * integer argument, Discord into an {@code INTEGER} option with a minimum and a maximum, the help into
 * {@code <amount:1-64>}. An argument type only describes itself; it never knows those platforms.
 * </p>
 */
public sealed interface ArgumentShape {

    /**
     * One word, up to the next space.
     *
     * @return the shape
     */
    static ArgumentShape word() {
        return Word.INSTANCE;
    }

    /**
     * Everything up to the end of the input, spaces included.
     *
     * @return the shape
     */
    static ArgumentShape greedy() {
        return Greedy.INSTANCE;
    }

    /**
     * A whole number without bounds.
     *
     * @return the shape
     */
    static ArgumentShape integer() {
        return new IntegerRange(Long.MIN_VALUE, Long.MAX_VALUE);
    }

    /**
     * A whole number between two bounds.
     *
     * @param min the smallest accepted value
     * @param max the largest accepted value
     * @return the shape
     */
    static ArgumentShape integer(long min, long max) {
        return new IntegerRange(min, max);
    }

    /**
     * A decimal number without bounds.
     *
     * @return the shape
     */
    static ArgumentShape decimal() {
        return new DecimalRange(-Double.MAX_VALUE, Double.MAX_VALUE);
    }

    /**
     * A decimal number between two bounds.
     *
     * @param min the smallest accepted value
     * @param max the largest accepted value
     * @return the shape
     */
    static ArgumentShape decimal(double min, double max) {
        return new DecimalRange(min, max);
    }

    /**
     * {@code true} or {@code false}.
     *
     * @return the shape
     */
    static ArgumentShape bool() {
        return Bool.INSTANCE;
    }

    /**
     * One value among a fixed list.
     *
     * @param values the accepted values
     * @return the shape
     */
    static ArgumentShape choice(List<String> values) {
        return new Choice(values);
    }

    /**
     * A shape the core does not know, that a platform may map to a native type, such as
     * {@code custom("player")} for an entity selector.
     *
     * @param id the identifier of the shape
     * @return the shape
     */
    static ArgumentShape custom(String id) {
        return new Custom(id);
    }

    /** One word. */
    enum Word implements ArgumentShape {
        /** The only instance. */
        INSTANCE
    }

    /** The rest of the input. */
    enum Greedy implements ArgumentShape {
        /** The only instance. */
        INSTANCE
    }

    /** {@code true} or {@code false}. */
    enum Bool implements ArgumentShape {
        /** The only instance. */
        INSTANCE
    }

    /**
     * A whole number between two bounds, both included.
     *
     * @param min the smallest accepted value
     * @param max the largest accepted value
     */
    record IntegerRange(long min, long max) implements ArgumentShape {
        /**
         * Creates the shape.
         *
         * @param min the smallest accepted value
         * @param max the largest accepted value
         * @throws IllegalArgumentException if {@code min > max}
         */
        public IntegerRange {
            if (min > max) {
                throw new IllegalArgumentException("min " + min + " is greater than max " + max);
            }
        }
    }

    /**
     * A decimal number between two bounds, both included.
     *
     * @param min the smallest accepted value
     * @param max the largest accepted value
     */
    record DecimalRange(double min, double max) implements ArgumentShape {
        /**
         * Creates the shape.
         *
         * @param min the smallest accepted value
         * @param max the largest accepted value
         * @throws IllegalArgumentException if a bound is not a number or {@code min > max}
         */
        public DecimalRange {
            if (Double.isNaN(min) || Double.isNaN(max) || min > max) {
                throw new IllegalArgumentException("Invalid range [" + min + ", " + max + "]");
            }
        }
    }

    /**
     * One value among a fixed list.
     *
     * @param values the accepted values, at least one
     */
    record Choice(List<String> values) implements ArgumentShape {
        /**
         * Creates the shape.
         *
         * @param values the accepted values
         * @throws IllegalArgumentException if there is no value
         */
        public Choice {
            values = List.copyOf(values);
            if (values.isEmpty()) {
                throw new IllegalArgumentException("A choice needs at least one value");
            }
        }
    }

    /**
     * A shape identified by a name that platforms may know.
     *
     * @param id the identifier of the shape
     */
    record Custom(String id) implements ArgumentShape {
        /**
         * Creates the shape.
         *
         * @param id the identifier of the shape
         * @throws IllegalArgumentException if the identifier is blank
         */
        public Custom {
            Objects.requireNonNull(id, "id");
            if (id.isBlank()) {
                throw new IllegalArgumentException("A custom shape needs an identifier");
            }
        }
    }
}
