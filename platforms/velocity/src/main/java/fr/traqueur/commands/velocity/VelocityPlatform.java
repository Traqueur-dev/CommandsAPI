package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.message.MessageSource;
import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;
import fr.traqueur.commands.velocity.internal.AddonBridges;
import fr.traqueur.commands.velocity.internal.PlayerType;
import fr.traqueur.commands.velocity.internal.ProxyRegistrar;
import fr.traqueur.commands.velocity.internal.ProxySenders;
import fr.traqueur.commands.velocity.internal.ServerType;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.slf4j.Logger;

import java.util.Objects;

/**
 * The Velocity platform. The commands go into the proxy's command manager; the plain messages are sent as
 * components, with their {@code &} colour codes translated.
 *
 * <p>Most plugins do not use this class: {@link VelocityCommands} creates the command manager.</p>
 */
public final class VelocityPlatform implements Platform<CommandSource> {

    private static final MessageSource TEXTS = MessageSource.of(VelocityMessageKeys.TEXTS);
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final Object plugin;
    private final ProxyServer proxy;
    private final PlatformLogger logger;
    private final ProxyRegistrar registrar;
    private final Capabilities capabilities;
    private final SenderAccess<CommandSource> senders = new ProxySenders();

    /**
     * Creates the platform of a plugin.
     *
     * @param plugin the plugin instance, the class annotated with {@code @Plugin}
     * @param proxy  the proxy
     * @param logger the logger of the plugin
     */
    public VelocityPlatform(Object plugin, ProxyServer proxy, Logger logger) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.proxy = Objects.requireNonNull(proxy, "proxy");
        this.logger = adapt(Objects.requireNonNull(logger, "logger"));
        this.registrar = new ProxyRegistrar(plugin, proxy.getCommandManager(), this.logger);
        this.capabilities = AddonBridges.capabilities(plugin, proxy.getCommandManager(), this.logger);
    }

    @Override
    public String name() {
        return "velocity";
    }

    @Override
    public Class<CommandSource> senderType() {
        return CommandSource.class;
    }

    @Override
    public SenderAccess<CommandSource> senders() {
        return senders;
    }

    @Override
    public MessageSink<CommandSource> messages() {
        return (sender, message) -> sender.sendMessage(LEGACY.deserialize(message.plainText()));
    }

    @Override
    public CommandRegistrar<CommandSource> registrar() {
        return registrar;
    }

    /** Runs the asynchronous commands on the proxy's scheduler. */
    @Override
    public ExecutionScheduler scheduler() {
        return task -> proxy.getScheduler().buildTask(plugin, task).schedule();
    }

    @Override
    public PlatformLogger logger() {
        return logger;
    }

    /** Registers the types of {@link Player} and {@link RegisteredServer}. */
    @Override
    public void contribute(ArgumentTypeRegistry<CommandSource> types) {
        types.register(Player.class, new PlayerType(proxy));
        types.register(RegisteredServer.class, new ServerType(proxy));
    }

    /** The English texts of the {@link VelocityMessageKeys}. */
    @Override
    public MessageSource texts() {
        return TEXTS;
    }

    private static PlatformLogger adapt(Logger logger) {
        return new PlatformLogger() {
            @Override
            public void warn(String message) {
                logger.warn(message);
            }

            @Override
            public void error(String message, Throwable cause) {
                logger.error(message, cause);
            }
        };
    }

    /**
     * {@inheritDoc}
     * <p>
     * The bridge of addon-brigadier: a manager that installs {@code Brigadier.addon()} registers its commands as
     * Brigadier commands, which the proxy sends to the clients. The labels follow the same rule as without it.
     * And the audiences of addon-adventure: a command source is an audience, which receives the components.
     * </p>
     */
    @Override
    public Capabilities capabilities() {
        return capabilities;
    }
}
