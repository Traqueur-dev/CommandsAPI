package fr.traqueur.commands.failure;

import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.requirement.Requirement;

import java.util.Objects;

/**
 * Why a command did not run, or did not end well. Every platform reports the same failures in the same
 * cases; a {@link FailureHandler} turns each one into the message sent to the sender.
 */
public sealed interface CommandFailure {

    /**
     * No registered command has this label.
     *
     * @param label the label the sender typed
     */
    record UnknownCommand(String label) implements CommandFailure {
        /**
         * Creates the failure.
         *
         * @param label the label the sender typed
         */
        public UnknownCommand {
            Objects.requireNonNull(label, "label");
        }
    }

    /**
     * The command is restricted to another type of sender.
     *
     * @param command      the command
     * @param expected     the type of sender the command needs
     * @param expectedName the name of this type for the sender, given by the platform, such as {@code "player"}
     */
    record WrongSender(CommandNode<?> command, Class<?> expected, String expectedName) implements CommandFailure {
        /**
         * Creates the failure.
         *
         * @param command      the command
         * @param expected     the type of sender the command needs
         * @param expectedName the name of this type for the sender
         */
        public WrongSender {
            Objects.requireNonNull(command, "command");
            Objects.requireNonNull(expected, "expected");
            Objects.requireNonNull(expectedName, "expectedName");
        }
    }

    /**
     * The sender lacks the permission of the command.
     *
     * @param command    the command
     * @param permission the permission
     */
    record NoPermission(CommandNode<?> command, String permission) implements CommandFailure {
        /**
         * Creates the failure.
         *
         * @param command    the command
         * @param permission the permission
         */
        public NoPermission {
            Objects.requireNonNull(command, "command");
            Objects.requireNonNull(permission, "permission");
        }
    }

    /**
     * The sender does not meet a requirement of the command.
     *
     * @param command     the command
     * @param requirement the requirement
     * @param message     the message the requirement gives
     */
    record RequirementFailed(CommandNode<?> command, Requirement<?> requirement, Message message)
            implements CommandFailure {
        /**
         * Creates the failure.
         *
         * @param command     the command
         * @param requirement the requirement
         * @param message     the message the requirement gives
         */
        public RequirementFailed {
            Objects.requireNonNull(command, "command");
            Objects.requireNonNull(requirement, "requirement");
            Objects.requireNonNull(message, "message");
        }
    }

    /**
     * The arguments do not match the command: one is missing, there are too many, or a subcommand is
     * expected.
     *
     * @param command the command
     * @param usage   how to use the command, such as {@code /give <target> [amount]}
     */
    record Usage(CommandNode<?> command, String usage) implements CommandFailure {
        /**
         * Creates the failure.
         *
         * @param command the command
         * @param usage   how to use the command
         */
        public Usage {
            Objects.requireNonNull(command, "command");
            Objects.requireNonNull(usage, "usage");
        }
    }

    /**
     * An argument could not be parsed.
     *
     * @param command   the command
     * @param parameter the parameter
     * @param input     what the sender typed
     * @param reason    the message the argument type gives
     */
    record InvalidArgument(CommandNode<?> command, Parameter<?> parameter, String input, Message reason)
            implements CommandFailure {
        /**
         * Creates the failure.
         *
         * @param command   the command
         * @param parameter the parameter
         * @param input     what the sender typed
         * @param reason    the message the argument type gives
         */
        public InvalidArgument {
            Objects.requireNonNull(command, "command");
            Objects.requireNonNull(parameter, "parameter");
            Objects.requireNonNull(input, "input");
            Objects.requireNonNull(reason, "reason");
        }
    }

    /**
     * The command threw an exception. The library logs it with its cause.
     *
     * @param command the command
     * @param cause   the exception, unwrapped from the exceptions of reflection and of futures
     */
    record ExecutionFailed(CommandNode<?> command, Throwable cause) implements CommandFailure {
        /**
         * Creates the failure.
         *
         * @param command the command
         * @param cause   the exception
         */
        public ExecutionFailed {
            Objects.requireNonNull(command, "command");
            Objects.requireNonNull(cause, "cause");
        }
    }
}
