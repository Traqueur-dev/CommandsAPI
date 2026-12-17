package fr.traqueur.testplugin;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.annotations.Annotations;
import fr.traqueur.commands.bukkit.BukkitCommands;
import fr.traqueur.commands.bukkit.BukkitMessageKeys;
import fr.traqueur.commands.bukkit.BukkitRequirements;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.message.MessageSource;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;

/** Registers commands in the command map, as on any Bukkit server: Spigot, Paper or Folia. */
public final class TestPlugin extends JavaPlugin {

    private CommandManager<CommandSender> commands;

    @Override
    public void onEnable() {
        // The plugin's texts come before those of the library, and may replace them
        commands = BukkitCommands.builder(this)
                .messages(MessageSource.of(Map.of(BukkitMessageKeys.REQUIREMENT_WORLD.id(), "&cGo to the lobby first.")))
                .build();

        // The class style: KitCommand declares its parameters as fields, and its subcommands
        commands.register(new KitCommand());

        // The builder style
        Parameter<Player> target = Parameter.required("target", Player.class);
        commands.register(Command.<CommandSender>named("heal")
                .aliases("h")
                .description("Heals a player")
                .permission("example.heal")
                .argument(target)
                .executes(context -> {
                    Player player = context.get(target);
                    player.setHealth(20);
                    context.sender().sendMessage("Healed " + player.getName());
                })
                .build());

        commands.register(Command.<CommandSender>named("lobbyonly")
                .senderType(Player.class)
                .requires(BukkitRequirements.inWorld("lobby"))
                .executes(context -> context.sender().sendMessage("You are in the lobby"))
                .build());

        // The annotations style: one class per command
        Annotations.of(commands).register(new WarpCommand());

        getLogger().info(commands.commands().size() + " commands registered");
    }

    @Override
    public void onDisable() {
        commands.unregisterAll();
    }
}
