package fr.traqueur.commands.argument;

import fr.traqueur.commands.internal.argument.BooleanType;
import fr.traqueur.commands.internal.argument.ChoiceType;
import fr.traqueur.commands.internal.argument.DecimalType;
import fr.traqueur.commands.internal.argument.DurationType;
import fr.traqueur.commands.internal.argument.EnumType;
import fr.traqueur.commands.internal.argument.StringType;
import fr.traqueur.commands.internal.argument.UuidType;
import fr.traqueur.commands.internal.argument.WholeNumberType;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * The argument types of the core.
 * <p>
 * The registry resolves the types of {@link ArgumentTypeRegistry#withDefaults()} by class; the methods with
 * bounds or values give a type to use explicitly on a parameter.
 * </p>
 */
public final class ArgumentTypes {

    private ArgumentTypes() {
    }

    /**
     * One word.
     *
     * @param <S> the type of the sender
     * @return the argument type
     */
    public static <S> ArgumentType<S, String> word() {
        return new StringType<>(false);
    }

    /**
     * The rest of the input, spaces included.
     *
     * @param <S> the type of the sender
     * @return the argument type
     */
    public static <S> ArgumentType<S, String> greedyString() {
        return new StringType<>(true);
    }

    /**
     * An {@code int}.
     *
     * @param <S> the type of the sender
     * @return the argument type
     */
    public static <S> ArgumentType<S, Integer> integer() {
        return integer(Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    /**
     * An {@code int} between two bounds, both included.
     *
     * @param min the smallest accepted value
     * @param max the largest accepted value
     * @param <S> the type of the sender
     * @return the argument type
     * @throws IllegalArgumentException if {@code min > max}
     */
    public static <S> ArgumentType<S, Integer> integer(int min, int max) {
        return new WholeNumberType<>(Integer.class, min, max, value -> (int) value);
    }

    /**
     * A {@code long}.
     *
     * @param <S> the type of the sender
     * @return the argument type
     */
    public static <S> ArgumentType<S, Long> longNumber() {
        return longNumber(Long.MIN_VALUE, Long.MAX_VALUE);
    }

    /**
     * A {@code long} between two bounds, both included.
     *
     * @param min the smallest accepted value
     * @param max the largest accepted value
     * @param <S> the type of the sender
     * @return the argument type
     * @throws IllegalArgumentException if {@code min > max}
     */
    public static <S> ArgumentType<S, Long> longNumber(long min, long max) {
        return new WholeNumberType<>(Long.class, min, max, value -> value);
    }

    /**
     * A finite {@code double}.
     *
     * @param <S> the type of the sender
     * @return the argument type
     */
    public static <S> ArgumentType<S, Double> decimal() {
        return decimal(-Double.MAX_VALUE, Double.MAX_VALUE);
    }

    /**
     * A finite {@code double} between two bounds, both included.
     *
     * @param min the smallest accepted value
     * @param max the largest accepted value
     * @param <S> the type of the sender
     * @return the argument type
     * @throws IllegalArgumentException if a bound is not a number or {@code min > max}
     */
    public static <S> ArgumentType<S, Double> decimal(double min, double max) {
        return new DecimalType<>(Double.class, min, max, value -> value);
    }

    /**
     * A finite {@code float}.
     *
     * @param <S> the type of the sender
     * @return the argument type
     */
    public static <S> ArgumentType<S, Float> floatNumber() {
        return new DecimalType<>(Float.class, -Float.MAX_VALUE, Float.MAX_VALUE, value -> (float) value);
    }

    /**
     * {@code true} or {@code false}, ignoring case.
     *
     * @param <S> the type of the sender
     * @return the argument type
     */
    public static <S> ArgumentType<S, Boolean> bool() {
        return new BooleanType<>();
    }

    /**
     * A UUID in its canonical form.
     *
     * @param <S> the type of the sender
     * @return the argument type
     */
    public static <S> ArgumentType<S, UUID> uuid() {
        return new UuidType<>();
    }

    /**
     * A duration such as {@code 1h30m}: numbers followed by {@code w}, {@code d}, {@code h}, {@code m},
     * {@code s} or {@code ms}.
     *
     * @param <S> the type of the sender
     * @return the argument type
     */
    public static <S> ArgumentType<S, Duration> duration() {
        return new DurationType<>();
    }

    /**
     * A constant of an enum, by name, ignoring case.
     *
     * @param type the enum
     * @param <S>  the type of the sender
     * @param <E>  the enum
     * @return the argument type
     * @throws IllegalArgumentException if the enum has no constant
     */
    public static <S, E extends Enum<E>> ArgumentType<S, E> enumeration(Class<E> type) {
        return new EnumType<>(type);
    }

    /**
     * One value among a fixed list, ignoring case. The value is produced as written in the list.
     *
     * @param values the accepted values
     * @param <S>    the type of the sender
     * @return the argument type
     * @throws IllegalArgumentException if there is no value
     */
    public static <S> ArgumentType<S, String> choice(String... values) {
        return new ChoiceType<>(List.of(values));
    }
}
