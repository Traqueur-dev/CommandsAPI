package fr.traqueur.commands.argument;

import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.message.MessageKey;

import java.util.Objects;
import java.util.function.Function;

/**
 * The result of parsing an argument: a value, or the message that tells the sender why the input is wrong.
 *
 * @param <T> the type of the value
 */
public sealed interface ParseResult<T> {

    /**
     * Returns a successful result.
     *
     * @param value the parsed value
     * @param <T>   the type of the value
     * @return the result
     */
    static <T> ParseResult<T> success(T value) {
        return new Success<>(value);
    }

    /**
     * Returns a failed result.
     *
     * @param reason the message sent to the sender
     * @param <T>    the type the value would have had
     * @return the result
     */
    static <T> ParseResult<T> failure(Message reason) {
        return new Failure<>(reason);
    }

    /**
     * Returns a failed result whose message receives the input as its {@code input} placeholder.
     *
     * @param reason the key of the message sent to the sender
     * @param input  the input that could not be parsed
     * @param <T>    the type the value would have had
     * @return the result
     */
    static <T> ParseResult<T> failure(MessageKey reason, String input) {
        return new Failure<>(reason.with("input", input));
    }

    /**
     * Tells whether the input was parsed.
     *
     * @return {@code true} for a success
     */
    default boolean isSuccess() {
        return this instanceof Success<T>;
    }

    /**
     * Transforms the value of a success; a failure stays the same failure.
     *
     * @param mapper the transformation
     * @param <R>    the type of the new value
     * @return the transformed result
     */
    default <R> ParseResult<R> map(Function<? super T, ? extends R> mapper) {
        return switch (this) {
            case Success<T> success -> new Success<>(mapper.apply(success.value()));
            case Failure<T> failure -> new Failure<>(failure.reason());
        };
    }

    /**
     * The input was parsed.
     *
     * @param value the parsed value
     * @param <T>   the type of the value
     */
    record Success<T>(T value) implements ParseResult<T> {
        /**
         * Creates a success.
         *
         * @param value the parsed value, not {@code null}
         */
        public Success {
            Objects.requireNonNull(value, "value");
        }
    }

    /**
     * The input could not be parsed.
     *
     * @param reason the message sent to the sender
     * @param <T>    the type the value would have had
     */
    record Failure<T>(Message reason) implements ParseResult<T> {
        /**
         * Creates a failure.
         *
         * @param reason the message sent to the sender
         */
        public Failure {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
