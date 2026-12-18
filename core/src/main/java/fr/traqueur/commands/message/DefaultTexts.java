package fr.traqueur.commands.message;

import java.util.Map;

/** The English texts of the core keys. */
final class DefaultTexts {

    static final Map<String, String> TEXTS = Map.ofEntries(
            Map.entry(MessageKeys.ARGUMENT_INVALID.id(), "'{input}' is not a valid argument."),
            Map.entry(MessageKeys.ARGUMENT_INTEGER_INVALID.id(), "'{input}' is not a whole number."),
            Map.entry(MessageKeys.ARGUMENT_DECIMAL_INVALID.id(), "'{input}' is not a number."),
            Map.entry(MessageKeys.ARGUMENT_NUMBER_TOO_SMALL.id(), "{input} is too small: the minimum is {min}."),
            Map.entry(MessageKeys.ARGUMENT_NUMBER_TOO_LARGE.id(), "{input} is too large: the maximum is {max}."),
            Map.entry(MessageKeys.ARGUMENT_BOOLEAN_INVALID.id(), "'{input}' is neither true nor false."),
            Map.entry(MessageKeys.ARGUMENT_CHOICE_INVALID.id(), "'{input}' is not one of: {choices}."),
            Map.entry(MessageKeys.ARGUMENT_UUID_INVALID.id(), "'{input}' is not a UUID."),
            Map.entry(MessageKeys.ARGUMENT_DURATION_INVALID.id(), "'{input}' is not a duration, such as 1h30m."),
            Map.entry(MessageKeys.REQUIREMENT_FAILED.id(), "You cannot use this command now ({requirement})."),
            Map.entry(MessageKeys.COMMAND_UNKNOWN.id(), "Unknown command: {label}."),
            Map.entry(MessageKeys.NO_PERMISSION.id(), "You do not have the permission to use this command."),
            Map.entry(MessageKeys.WRONG_SENDER.id(), "Only a {sender} can use this command."),
            Map.entry(MessageKeys.USAGE.id(), "Usage: {usage}"),
            Map.entry(MessageKeys.EXECUTION_FAILED.id(), "An error occurred while running this command."));

    private DefaultTexts() {
    }
}
