package fr.traqueur.commands.velocity.internal.brigadier;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.CommandSource;
import fr.traqueur.commands.brigadier.BrigadierBridge;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.spi.CommandRegistrar.Registration;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.velocity.internal.ProxyLabels;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers the nodes of addon-brigadier in the proxy's command manager, as Brigadier commands: the proxy sends
 * them to the clients, which then check the typed arguments. Each label gets a node of that name, so that the
 * proxy registers every label the same way. The labels follow {@link ProxyLabels}.
 */
public final class VelocityBrigadierBridge implements BrigadierBridge<CommandSource, CommandSource> {

    private final Object plugin;
    private final CommandManager commands;
    private final PlatformLogger logger;

    private VelocityBrigadierBridge(Object plugin, CommandManager commands, PlatformLogger logger) {
        this.plugin = plugin;
        this.commands = commands;
        this.logger = logger;
    }

    /**
     * Creates the bridge of a plugin. Called by reflection, by the platform.
     *
     * @param plugin   the plugin instance
     * @param commands the proxy's command manager
     * @param logger   where the warnings go
     * @return the bridge
     */
    public static VelocityBrigadierBridge create(Object plugin, CommandManager commands, PlatformLogger logger) {
        return new VelocityBrigadierBridge(plugin, commands, logger);
    }

    @Override
    public CommandSource sender(CommandSource source) {
        return source;
    }

    @Override
    public Registration register(LiteralCommandNode<CommandSource> node, CommandNode<CommandSource> command) {
        List<CommandMeta> metas = new ArrayList<>();
        for (String label : ProxyLabels.available(command, commands, logger)) {
            CommandMeta meta = commands.metaBuilder(label).plugin(plugin).build();
            commands.register(meta, new BrigadierCommand(named(node, label)));
            metas.add(meta);
        }
        return () -> metas.forEach(commands::unregister);
    }

    /** The node under another name: same requirement, same command, same arguments. */
    private static LiteralCommandNode<CommandSource> named(LiteralCommandNode<CommandSource> node, String label) {
        if (node.getLiteral().equals(label)) {
            return node;
        }
        LiteralArgumentBuilder<CommandSource> copy = LiteralArgumentBuilder.<CommandSource>literal(label)
                .requires(node.getRequirement())
                .executes(node.getCommand());
        node.getChildren().forEach(copy::then);
        return copy.build();
    }
}
