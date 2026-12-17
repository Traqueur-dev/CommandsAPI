package fr.traqueur.commands.spi;

import fr.traqueur.commands.command.CommandNode;

/**
 * Registers commands with the host: in Bukkit's command map, as a Velocity command, as a Discord slash
 * command. The registrar receives a whole root command and the dispatcher to call when the host runs it.
 *
 * @param <S> the type of the sender
 */
public interface CommandRegistrar<S> {

    /**
     * Registers a root command with the host.
     * <p>
     * When the label is already used and the command's {@link CommandNode#labelPolicy() policy} is
     * {@link fr.traqueur.commands.command.LabelPolicy#TAKE_OVER TAKE_OVER}, the registrar takes it, and gives
     * it back when the returned registration is undone.
     * </p>
     *
     * @param root       the root command
     * @param dispatcher what to call when the host runs the command or asks for suggestions
     * @return the registration, undone when the command is unregistered
     */
    Registration register(CommandNode<S> root, Dispatcher<S> dispatcher);

    /**
     * Tells the host that the commands changed, for instance to send the new list to the players. The manager
     * calls it after each change.
     */
    default void refresh() {
    }

    /**
     * A command registered with the host.
     */
    @FunctionalInterface
    interface Registration {

        /**
         * Removes the command from the host, and gives back a label it took to the previous command.
         */
        void unregister();
    }
}
