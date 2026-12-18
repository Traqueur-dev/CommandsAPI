package fr.traqueur.commands.velocity.internal;

import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.CommandSource;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.spi.PlatformLogger;

import java.util.List;
import java.util.Objects;

/**
 * Registers the root commands in the proxy's command manager.
 *
 * <p>The labels follow {@link ProxyLabels}: a label in use is left out, unless the command takes it over.</p>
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
        List<String> labels = ProxyLabels.available(root, commands, logger);
        if (labels.isEmpty()) {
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
