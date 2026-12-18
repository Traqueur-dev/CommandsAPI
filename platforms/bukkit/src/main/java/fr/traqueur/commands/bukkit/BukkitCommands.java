package fr.traqueur.commands.bukkit;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.CommandManagerBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

/**
 * Creates the command manager of a Bukkit plugin.
 *
 * <pre>{@code
 * private CommandManager<CommandSender> commands;
 *
 * public void onEnable() {
 *     commands = BukkitCommands.create(this);
 *     commands.register(Command.<CommandSender>named("heal")
 *             .senderType(Player.class)
 *             .executes(context -> ((Player) context.sender()).setHealth(20))
 *             .build());
 * }
 *
 * public void onDisable() {
 *     commands.unregisterAll();
 * }
 * }</pre>
 *
 * <p>Unregister the commands when the plugin is disabled: the server keeps them in its command map otherwise,
 * and they refuse to run.</p>
 */
public final class BukkitCommands {

    private BukkitCommands() {
    }

    /**
     * Starts the command manager of a plugin, to install addons or to give the plugin's texts.
     *
     * @param plugin the plugin
     * @return the builder of the manager
     */
    public static CommandManagerBuilder<CommandSender> builder(Plugin plugin) {
        return CommandManager.builder(new BukkitPlatform(plugin));
    }

    /**
     * Creates the command manager of a plugin, with the default texts.
     *
     * @param plugin the plugin
     * @return the manager
     */
    public static CommandManager<CommandSender> create(Plugin plugin) {
        return builder(plugin).build();
    }
}
