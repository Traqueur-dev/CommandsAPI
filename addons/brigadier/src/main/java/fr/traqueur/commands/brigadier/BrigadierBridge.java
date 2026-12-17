package fr.traqueur.commands.brigadier;

import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.spi.CommandRegistrar.Registration;

import java.util.Optional;

/**
 * What the addon needs from a host that runs Brigadier: the capability a platform provides, by class name, for
 * the addon to work on it.
 *
 * <pre>{@code
 * Capabilities.builder()
 *     .provide("fr.traqueur.commands.brigadier.BrigadierBridge", () -> new PaperBrigadierBridge(plugin))
 *     .build();
 * }</pre>
 *
 * @param <S> the type of the sender of the platform
 * @param <C> the type of the Brigadier source of the host
 */
public interface BrigadierBridge<S, C> {

    /**
     * Finds the sender behind a Brigadier source.
     *
     * @param source the source
     * @return the sender
     */
    S sender(C source);

    /**
     * Gives a root command to the host, under its aliases too.
     *
     * <p>The host decides what a label in use becomes, by the command's
     * {@link CommandNode#labelPolicy() label policy}.</p>
     *
     * @param node    the node of the command, named after it
     * @param command the command, for its aliases, description and label policy
     * @return what takes the command back
     */
    Registration register(LiteralCommandNode<C> node, CommandNode<S> command);

    /**
     * Gives a host type for an argument the host parses better than the library, in {@link MessageMode#STRICT}.
     *
     * @param type the argument type of the parameter
     * @return the host's argument, or empty for a node built from the type's shape
     */
    default Optional<NativeArgument<C>> nativeArgument(ArgumentType<S, ?> type) {
        return Optional.empty();
    }

    /** Sends the command tree again to the clients, after the commands changed. */
    default void refresh() {
    }
}
