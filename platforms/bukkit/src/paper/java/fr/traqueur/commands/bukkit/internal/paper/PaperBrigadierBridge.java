package fr.traqueur.commands.bukkit.internal.paper;

import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.brigadier.BrigadierBridge;
import fr.traqueur.commands.brigadier.NativeArgument;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.spi.CommandRegistrar.Registration;
import fr.traqueur.commands.spi.PlatformLogger;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Hands the nodes of addon-brigadier to Paper.
 * <p>
 * Paper asks for the commands when it builds its command tree: once the plugins are enabled, then on each
 * {@code /minecraft:reload}. The bridge keeps the latest node of each command and hands them all each time. So a
 * command registered in {@code onEnable} is there at startup, and one whose label is new after that answers from
 * the next reload: a warning says so. An unregistered command keeps its node until then, hidden from the clients
 * and answering as unknown; registered again, it shows again, with the node built the first time.
 * </p>
 * <p>
 * Paper decides who holds a plain label: a label another command holds stays with it, whatever the label policy
 * of the command, and the command answers under {@code <plugin>:<label>}. A warning says so.
 * </p>
 */
public final class PaperBrigadierBridge implements BrigadierBridge<CommandSender, CommandSourceStack> {

    private final String namespace;
    private final PlatformLogger logger;
    private final Runnable refresher;
    private final Function<ArgumentType<CommandSender, ?>, Optional<NativeArgument<CommandSourceStack>>> natives;
    private final Map<String, LiveNode> live = new LinkedHashMap<>();
    private final Set<String> handed = new HashSet<>();
    private boolean built;

    PaperBrigadierBridge(String namespace, PlatformLogger logger, Runnable refresher,
                         Function<ArgumentType<CommandSender, ?>, Optional<NativeArgument<CommandSourceStack>>> natives,
                         Consumer<Consumer<Commands>> commandsEvent) {
        this.namespace = namespace.toLowerCase(Locale.ROOT);
        this.logger = logger;
        this.refresher = refresher;
        this.natives = natives;
        commandsEvent.accept(this::handOver);
    }

    /**
     * Creates the bridge of a plugin and listens to Paper's commands event. Called by reflection, by the platform.
     *
     * @param plugin    the plugin that owns the commands
     * @param logger    where the warnings go
     * @param refresher sends the command tree again to the players
     * @return the bridge
     */
    public static PaperBrigadierBridge create(Plugin plugin, PlatformLogger logger, Runnable refresher) {
        return new PaperBrigadierBridge(plugin.getName(), logger, refresher, new PaperNativeTypes(),
                handler -> plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS,
                        event -> handler.accept(event.registrar())));
    }

    @Override
    public CommandSender sender(CommandSourceStack source) {
        return source.getSender();
    }

    @Override
    public synchronized Registration register(LiteralCommandNode<CommandSourceStack> node, CommandNode<CommandSender> command) {
        String label = node.getLiteral();
        LiveNode entry = new LiveNode(node, command);
        live.put(label, entry);
        if (built && !handed.contains(label)) {
            logger.warn("Command '" + label + "' was registered after Paper built its command tree: it answers"
                    + " after the next /minecraft:reload. Register the commands in onEnable.");
        }
        return () -> {
            synchronized (this) {
                live.remove(label, entry);
            }
        };
    }

    @Override
    public Optional<NativeArgument<CommandSourceStack>> nativeArgument(ArgumentType<CommandSender, ?> type) {
        return natives.apply(type);
    }

    /** Sends the command tree again to the players, once Paper has the nodes: before, there is nothing to send. */
    @Override
    public void refresh() {
        boolean send;
        synchronized (this) {
            send = built;
        }
        if (send) {
            refresher.run();
        }
    }

    /** Hands every node to Paper, which asks for them when it builds its command tree. */
    synchronized void handOver(Commands registrar) {
        built = true;
        handed.clear();
        for (LiveNode entry : live.values()) {
            String label = entry.node().getLiteral();
            String description = entry.command().description();
            Set<String> labels = registrar.register(entry.node(), description.isEmpty() ? null : description,
                    entry.command().aliases());
            handed.add(label);
            if (!labels.contains(label)) {
                logger.warn("Command '" + label + "' could not take its label, which another command holds: '/"
                        + namespace + ":" + label + "' answers instead.");
            }
        }
    }

    private record LiveNode(LiteralCommandNode<CommandSourceStack> node, CommandNode<CommandSender> command) {
    }
}
