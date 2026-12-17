package fr.traqueur.commands.message;

/**
 * The keys of the messages the core sends.
 * <p>
 * Each constant lists the placeholders its message receives.
 * </p>
 */
public final class MessageKeys {

    /** An argument is not valid. Placeholders: {@code input}. */
    public static final MessageKey ARGUMENT_INVALID = MessageKey.of("argument.invalid");

    /** An argument is not a whole number. Placeholders: {@code input}. */
    public static final MessageKey ARGUMENT_INTEGER_INVALID = MessageKey.of("argument.integer.invalid");

    /** An argument is not a number. Placeholders: {@code input}. */
    public static final MessageKey ARGUMENT_DECIMAL_INVALID = MessageKey.of("argument.decimal.invalid");

    /** A number is below the minimum. Placeholders: {@code input}, {@code min}. */
    public static final MessageKey ARGUMENT_NUMBER_TOO_SMALL = MessageKey.of("argument.number.too-small");

    /** A number is above the maximum. Placeholders: {@code input}, {@code max}. */
    public static final MessageKey ARGUMENT_NUMBER_TOO_LARGE = MessageKey.of("argument.number.too-large");

    /** An argument is neither {@code true} nor {@code false}. Placeholders: {@code input}. */
    public static final MessageKey ARGUMENT_BOOLEAN_INVALID = MessageKey.of("argument.boolean.invalid");

    /** An argument is not one of the accepted values. Placeholders: {@code input}, {@code choices}. */
    public static final MessageKey ARGUMENT_CHOICE_INVALID = MessageKey.of("argument.choice.invalid");

    /** An argument is not a UUID. Placeholders: {@code input}. */
    public static final MessageKey ARGUMENT_UUID_INVALID = MessageKey.of("argument.uuid.invalid");

    /** An argument is not a duration such as {@code 1h30m}. Placeholders: {@code input}. */
    public static final MessageKey ARGUMENT_DURATION_INVALID = MessageKey.of("argument.duration.invalid");

    /** The sender does not meet a requirement. Placeholders: {@code requirement}. */
    public static final MessageKey REQUIREMENT_FAILED = MessageKey.of("requirement.failed");

    /** No command has this label. Placeholders: {@code label}. */
    public static final MessageKey COMMAND_UNKNOWN = MessageKey.of("command.unknown");

    /** The sender lacks the permission of the command. Placeholders: {@code permission}. */
    public static final MessageKey NO_PERMISSION = MessageKey.of("command.no-permission");

    /** The command is restricted to another type of sender. Placeholders: {@code sender}. */
    public static final MessageKey WRONG_SENDER = MessageKey.of("command.wrong-sender");

    /** The arguments do not match the command: shows how to use it. Placeholders: {@code usage}. */
    public static final MessageKey USAGE = MessageKey.of("command.usage");

    /** The command threw an exception. No placeholder. */
    public static final MessageKey EXECUTION_FAILED = MessageKey.of("command.execution-failed");

    private MessageKeys() {
    }
}
