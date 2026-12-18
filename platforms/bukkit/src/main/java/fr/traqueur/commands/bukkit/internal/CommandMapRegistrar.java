package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.LabelPolicy;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.spi.PlatformLogger;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Registers the root commands in the server's command map, under their labels and under
 * {@code <plugin>:<label>}.
 *
 * <p>A label held by another command stays with it, unless the command takes it over: the holder is then moved
 * to its namespaced label, and gets the plain one back when the command is unregistered.</p>
 */
public final class CommandMapRegistrar implements CommandRegistrar<CommandSender> {

    private static final List<String> SERVER_NAMESPACES = List.of("minecraft", "bukkit", "spigot", "paper");

    private final Plugin plugin;
    private final CommandMapAccess access;
    private final PlatformLogger logger;
    private final Runnable refresher;

    /**
     * Creates the registrar.
     *
     * @param plugin    the plugin the commands belong to
     * @param access    the command map
     * @param logger    where to report the labels the commands could not get
     * @param refresher sends the new command tree to the players
     */
    public CommandMapRegistrar(Plugin plugin, CommandMapAccess access, PlatformLogger logger, Runnable refresher) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.access = Objects.requireNonNull(access, "access");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.refresher = Objects.requireNonNull(refresher, "refresher");
    }

    @Override
    public Registration register(CommandNode<CommandSender> root, Dispatcher<CommandSender> dispatcher) {
        CommandMap map = access.map();
        BridgeCommand command = new BridgeCommand(root, plugin, dispatcher);
        String namespace = plugin.getName().toLowerCase(Locale.ROOT);
        boolean takeOver = root.labelPolicy() == LabelPolicy.TAKE_OVER;

        List<Taken> taken = new ArrayList<>();
        List<String> held = new ArrayList<>();
        for (String label : root.labels()) {
            Command holder = map.getCommand(label);
            if (holder == null) {
                continue;
            }
            if (takeOver) {
                taken.add(release(label, holder));
            } else {
                held.add(label);
            }
        }

        map.register(root.name(), namespace, command);

        for (String label : root.labels()) {
            Command answering = map.getCommand(label);
            if (answering == command) {
                continue;
            }
            if (takeOver) {
                logger.warn("Cannot take over the label '" + label + "': it is still held by " + ownerOf(answering)
                        + ". '/" + namespace + ":" + label + "' runs the command instead.");
            } else if (held.contains(label)) {
                logger.warn("The label '" + label + "' is already used by " + ownerOf(answering)
                        + ", which keeps it: '/" + namespace + ":" + label + "' runs the command instead."
                        + " Use takeOverLabel() to take the label.");
            }
        }

        return () -> {
            if (!access.remove(command)) {
                logger.warn("Cannot remove the command '" + root.name() + "' from the command map of this server:"
                        + " it stays registered until the server restarts.");
            }
            taken.forEach(this::restore);
        };
    }

    @Override
    public void refresh() {
        refresher.run();
    }

    /**
     * Makes the command holding a label give it up. The command map refuses a label whose holder still claims it
     * ({@code holder.getLabel().equals(label)}) and lets a command be relabelled only while it is detached: so the
     * holder is detached, moved to its namespaced label, and attached again. Its namespaced entry keeps pointing at
     * it, and the next registration takes the plain label.
     *
     * <p>Best effort: on a server whose map is a view over Brigadier, a vanilla command is a new wrapper at each
     * lookup, so this changes nothing, but such a server lets the registration take the label by itself.</p>
     */
    private Taken release(String label, Command holder) {
        CommandMap map = access.map();
        String originalLabel = holder.getLabel();
        if (originalLabel.equalsIgnoreCase(label)) {
            holder.unregister(map);
            holder.setLabel(namespaceOf(holder, label) + ":" + label);
            holder.register(map);
        }
        return new Taken(label, holder, originalLabel);
    }

    /** Gives a taken label back to its holder, unless something else took it in the meantime. */
    private void restore(Taken taken) {
        CommandMap map = access.map();
        Command holder = taken.holder();
        access.knownCommands().ifPresent(known -> known.putIfAbsent(taken.label(), holder));
        if (map.getCommand(taken.label()) == holder && !holder.getLabel().equals(taken.originalLabel())) {
            holder.unregister(map);
            holder.setLabel(taken.originalLabel());
            holder.register(map);
        }
    }

    private String namespaceOf(Command command, String label) {
        Optional<String> registered = access.knownCommands().flatMap(known -> known.entrySet().stream()
                .filter(entry -> entry.getValue() == command && entry.getKey().endsWith(":" + label))
                .map(entry -> entry.getKey().substring(0, entry.getKey().length() - label.length() - 1))
                .findFirst());
        if (registered.isPresent()) {
            return registered.get();
        }
        List<String> candidates = new ArrayList<>();
        if (command instanceof PluginIdentifiableCommand identifiable) {
            candidates.add(identifiable.getPlugin().getName().toLowerCase(Locale.ROOT));
        }
        candidates.addAll(SERVER_NAMESPACES);
        CommandMap map = access.map();
        return candidates.stream()
                .filter(candidate -> map.getCommand(candidate + ":" + label) == command)
                .findFirst()
                .orElse("overridden");
    }

    private static String ownerOf(Command command) {
        if (command instanceof PluginIdentifiableCommand identifiable) {
            return "the plugin " + identifiable.getPlugin().getName();
        }
        return "the server";
    }

    private record Taken(String label, Command holder, String originalLabel) {
    }
}
