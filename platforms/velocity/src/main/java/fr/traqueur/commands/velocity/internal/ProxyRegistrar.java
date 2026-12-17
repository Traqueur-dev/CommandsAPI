package fr.traqueur.commands.velocity.internal;

import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.CommandSource;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.LabelPolicy;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.spi.PlatformLogger;

import java.util.List;
import java.util.Objects;

/**
 * Registers the root commands in the proxy's command manager.
 *
 * <p>Velocity replaces the command of a label registered again, and has no prefixed labels: a label in use is
 * left out of the registration, unless the command takes it over. Velocity cannot give a taken label back, as its
 * API does not hand out the command it replaces: the label stays free when the command is unregistered.</p>
 */
public final class ProxyRegistrar implements CommandRegistrar<CommandSource> {

    private final Object plugin;
    private final CommandManager commands;
    private final PlatformLogger logger;

    /**
     * Creates the registrar.
     *
     * @param plugin   the plugin instance the commands belong to
     * @param commands the command manager of the proxy
     * @param logger   where to report the labels the commands could not get
     */
    public ProxyRegistrar(Object plugin, CommandManager commands, PlatformLogger logger) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.commands = Objects.requireNonNull(commands, "commands");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public Registration register(CommandNode<CommandSource> root, Dispatcher<CommandSource> dispatcher) {
        boolean takeOver = root.labelPolicy() == LabelPolicy.TAKE_OVER;
        List<String> labels = root.labels().stream()
                .filter(label -> {
                    if (!commands.hasCommand(label)) {
                        return true;
                    }
                    if (takeOver) {
                        logger.warn("The label '" + label + "' is taken over from another command:"
                                + " Velocity cannot give it back when the command is unregistered.");
                        return true;
                    }
                    logger.warn("The label '" + label + "' is already used by another command, which keeps it."
                            + " Use takeOverLabel() to take the label.");
                    return false;
                })
                .toList();
        if (labels.isEmpty()) {
            logger.warn("The command '" + root.name() + "' is not registered: all its labels are in use.");
            return () -> {
            };
        }
        CommandMeta meta = commands.metaBuilder(labels.getFirst())
                .aliases(labels.subList(1, labels.size()).toArray(String[]::new))
                .plugin(plugin)
                .build();
        commands.register(meta, new BridgeCommand(dispatcher));
        return () -> commands.unregister(meta);
    }
}
