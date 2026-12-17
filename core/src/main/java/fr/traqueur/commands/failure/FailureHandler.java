package fr.traqueur.commands.failure;

import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.message.MessageKeys;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

/**
 * Turns a failure into the message sent to the sender.
 * <p>
 * {@link #defaults()} gives the messages of {@link MessageKeys}; {@link #on(Class, BiFunction)} changes the
 * message of one type of failure and keeps the others:
 * </p>
 * <pre>{@code
 * FailureHandler<CommandSender> failures = FailureHandler.<CommandSender>defaults()
 *     .on(CommandFailure.NoPermission.class, (sender, failure) -> Optional.empty()); // say nothing
 * }</pre>
 *
 * @param <S> the type of the sender
 */
@FunctionalInterface
public interface FailureHandler<S> {

    /**
     * Returns the handler of the core: each failure gives its message from {@link MessageKeys}; an invalid
     * argument or a failed requirement gives the message of its argument type or requirement.
     *
     * @param <S> the type of the sender
     * @return the handler
     */
    static <S> FailureHandler<S> defaults() {
        return (sender, failure) -> Optional.of(switch (failure) {
            case CommandFailure.UnknownCommand unknown -> MessageKeys.COMMAND_UNKNOWN.with("label", unknown.label());
            case CommandFailure.WrongSender wrong -> MessageKeys.WRONG_SENDER.with("sender", wrong.expectedName());
            case CommandFailure.NoPermission noPermission ->
                    MessageKeys.NO_PERMISSION.with("permission", noPermission.permission());
            case CommandFailure.RequirementFailed requirement -> requirement.message();
            case CommandFailure.Usage usage -> MessageKeys.USAGE.with("usage", usage.usage());
            case CommandFailure.InvalidArgument invalid -> invalid.reason();
            case CommandFailure.ExecutionFailed ignored -> MessageKeys.EXECUTION_FAILED.message();
        });
    }

    /**
     * Returns the message for a failure.
     *
     * @param sender  the sender of the command
     * @param failure the failure
     * @return the message, or empty to send nothing
     */
    Optional<Message> handle(S sender, CommandFailure failure);

    /**
     * Returns a handler that handles one type of failure with a function, and the others with this handler.
     *
     * @param type    the type of failure
     * @param handler the function that gives its message, or empty to send nothing
     * @param <F>     the type of failure
     * @return the combined handler
     */
    default <F extends CommandFailure> FailureHandler<S> on(Class<F> type,
                                                            BiFunction<? super S, ? super F, Optional<Message>> handler) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handler, "handler");
        FailureHandler<S> others = this;
        return (sender, failure) -> type.isInstance(failure)
                ? handler.apply(sender, type.cast(failure))
                : others.handle(sender, failure);
    }
}
