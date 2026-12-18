package fr.traqueur.commands.brigadier.internal;

import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.brigadier.BrigadierBridge;
import fr.traqueur.commands.brigadier.MessageMode;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.Dispatcher;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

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
    private final Set<String> held = ConcurrentHashMap.newKeySet();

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
        String name = root.name();
        // A host may keep a node until it rebuilds its tree, as Paper does: the node hides itself once the
        // library no longer holds its command, and shows again if the command comes back.
        BooleanSupplier isHeld = () -> held.contains(name);
        LiteralCommandNode<C> node = switch (mode) {
            case STRICT -> new StrictTree<>(bridge, types, dispatcher).build(root, isHeld);
            case LIBRARY -> new LibraryTree<>(bridge, dispatcher).build(root, isHeld);
        };
        held.add(name);
        Registration registration = bridge.register(node, root);
        return () -> {
            held.remove(name);
            registration.unregister();
        };
    }

    @Override
    public void refresh() {
        bridge.refresh();
    }
}
