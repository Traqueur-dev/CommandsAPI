package fr.traqueur.commands.command;

/**
 * What a command does.
 * <p>
 * An exception thrown here is caught by the library, logged with its cause, and reported to the sender as a
 * failed execution.
 * </p>
 *
 * @param <S> the type of the sender
 */
@FunctionalInterface
public interface CommandExecutor<S> {

    /**
     * Runs the command.
     *
     * @param context the sender, the command and the parsed arguments
     * @throws Exception if the command fails
     */
    void execute(CommandContext<S> context) throws Exception;
}
