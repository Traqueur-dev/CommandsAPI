package fr.traqueur.commands.bukkit;

import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.bukkit.internal.BukkitSenders;
import fr.traqueur.commands.bukkit.internal.CommandMapAccess;
import fr.traqueur.commands.bukkit.internal.CommandMapRegistrar;
import fr.traqueur.commands.bukkit.internal.OfflinePlayerType;
import fr.traqueur.commands.bukkit.internal.PaperBridges;
import fr.traqueur.commands.bukkit.internal.PlayerType;
import fr.traqueur.commands.bukkit.internal.ServerThreads;
import fr.traqueur.commands.bukkit.internal.WorldType;
import fr.traqueur.commands.message.MessageSource;
import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Objects;

/**
 * The Bukkit platform: Spigot, Paper and their forks, Folia included. The commands go into the server's command
 * map; the plain messages are sent with their {@code &} colour codes translated.
 *
 * <p>Most plugins do not use this class: {@link BukkitCommands} creates the command manager.</p>
 */
public final class BukkitPlatform implements Platform<CommandSender> {

    private static final MessageSource TEXTS = MessageSource.of(BukkitMessageKeys.TEXTS);

    private final Plugin plugin;
    private final PlatformLogger logger;
    private final CommandMapRegistrar registrar;
    private final ExecutionScheduler scheduler;
    private final SenderAccess<CommandSender> senders = new BukkitSenders();
    private final Capabilities capabilities;

    /**
     * Creates the platform of a plugin.
     *
     * @param plugin the plugin the commands belong to
     * @throws IllegalStateException if the server has no command map the library can find
     */
    public BukkitPlatform(Plugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        this.plugin = plugin;
        this.logger = PlatformLogger.of(plugin.getLogger());
        ServerThreads threads = new ServerThreads(plugin);
        this.scheduler = threads.async();
        this.registrar = new CommandMapRegistrar(plugin, CommandMapAccess.of(plugin.getServer()), logger,
                threads::updateCommands);
        this.capabilities = PaperBridges.capabilities(plugin, logger, threads::updateCommands);
    }

    @Override
    public String name() {
        return "bukkit";
    }

    @Override
    public Class<CommandSender> senderType() {
        return CommandSender.class;
    }

    @Override
    public SenderAccess<CommandSender> senders() {
        return senders;
    }

    @Override
    public MessageSink<CommandSender> messages() {
        return (sender, message) -> sender.sendMessage(ChatColor.translateAlternateColorCodes('&', message.plainText()));
    }

    @Override
    public CommandRegistrar<CommandSender> registrar() {
        return registrar;
    }

    @Override
    public ExecutionScheduler scheduler() {
        return scheduler;
    }

    @Override
    public PlatformLogger logger() {
        return logger;
    }

    /** Registers the types of {@link Player}, {@link OfflinePlayer} and {@link World}. */
    @Override
    public void contribute(ArgumentTypeRegistry<CommandSender> types) {
        types.register(Player.class, new PlayerType(plugin::getServer));
        types.register(OfflinePlayer.class, new OfflinePlayerType(plugin::getServer));
        types.register(World.class, new WorldType(plugin::getServer));
    }

    /** The English texts of the {@link BukkitMessageKeys}. */
    /**
     * {@inheritDoc}
     * <p>
     * On Paper, the bridge of addon-brigadier: a manager that installs {@code Brigadier.addon()} hands its commands
     * to Paper as Brigadier nodes, with the vanilla types for players and worlds. Paper builds its command tree
     * once the plugins are enabled and on each {@code /minecraft:reload}: register the commands in
     * {@code onEnable}. A label another command holds stays with it, whatever the label policy. And the audiences
     * of addon-adventure: a command sender is an audience, which receives the components. On Spigot, the
     * platform provides neither.
     * </p>
     */
    @Override
    public Capabilities capabilities() {
        return capabilities;
    }

    @Override
    public MessageSource texts() {
        return TEXTS;
    }
}
