package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.CommandManagerBuilder;
import org.slf4j.Logger;

/**
 * Creates the command manager of a Velocity plugin.
 *
 * <pre>{@code
 * @Subscribe
 * public void onProxyInitialization(ProxyInitializeEvent event) {
 *     CommandManager<CommandSource> commands = VelocityCommands.create(this, proxy, logger);
 *     commands.register(Command.<CommandSource>named("hub")
 *             .senderType(Player.class)
 *             .executes(context -> ((Player) context.sender()).createConnectionRequest(lobby).fireAndForget())
 *             .build());
 * }
 * }</pre>
 */
public final class VelocityCommands {

    private VelocityCommands() {
    }

    /**
     * Starts the command manager of a plugin, to install addons or to give the plugin's texts.
     *
     * @param plugin the plugin instance, the class annotated with {@code @Plugin}
     * @param proxy  the proxy
     * @param logger the logger of the plugin
     * @return the builder of the manager
     */
    public static CommandManagerBuilder<CommandSource> builder(Object plugin, ProxyServer proxy, Logger logger) {
        return CommandManager.builder(new VelocityPlatform(plugin, proxy, logger));
    }

    /**
     * Creates the command manager of a plugin, with the default texts.
     *
     * @param plugin the plugin instance, the class annotated with {@code @Plugin}
     * @param proxy  the proxy
     * @param logger the logger of the plugin
     * @return the manager
     */
    public static CommandManager<CommandSource> create(Object plugin, ProxyServer proxy, Logger logger) {
        return builder(plugin, proxy, logger).build();
    }
}
