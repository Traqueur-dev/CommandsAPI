package fr.traqueur.commands.command;

import java.io.Serial;

/**
 * Thrown when a command is built with a definition that cannot work, such as an optional parameter
 * followed by a required one. The message names the command and what is wrong.
 */
public final class InvalidCommandException extends IllegalArgumentException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param path    the path of the command, such as {@code "shop give"}
     * @param problem what is wrong
     */
    public InvalidCommandException(String path, String problem) {
        super("Command '" + path + "': " + problem);
    }
}
