package fr.traqueur.commands.brigadier.internal;

import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.brigadier.BrigadierBridge;
import fr.traqueur.commands.brigadier.MessageMode;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.Dispatcher;

/**
 * Builds the Brigadier node of each root command, in the mode of the addon, and hands it to the host.
 *
 * @param <S> the type of the sender
 * @param <C> the type of the Brigadier source
 */
public final class BrigadierRegistrar<S, C> implements CommandRegistrar<S> {

    private final BrigadierBridge<S, C> bridge;
    private final ArgumentTypeRegistry<S> types;
    private final MessageMode mode;

    /**
     * Creates the registrar.
     *
     * @param bridge the host
     * @param types  the argument types, for the shape of each parameter
     * @param mode   who checks the arguments and the permissions
     */
    public BrigadierRegistrar(BrigadierBridge<S, C> bridge, ArgumentTypeRegistry<S> types, MessageMode mode) {
        this.bridge = bridge;
        this.types = types;
        this.mode = mode;
    }

    @Override
    public Registration register(CommandNode<S> root, Dispatcher<S> dispatcher) {
        LiteralCommandNode<C> node = switch (mode) {
            case STRICT -> new StrictTree<>(bridge, types, dispatcher).build(root);
            case LIBRARY -> new LibraryTree<>(bridge, dispatcher).build(root);
        };
        return bridge.register(node, root);
    }

    @Override
    public void refresh() {
        bridge.refresh();
    }
}
