package fr.traqueur.papertest;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.adventure.Adventure;
import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.brigadier.Brigadier;
import fr.traqueur.commands.bukkit.BukkitCommands;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.message.MessageSource;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;

/**
 * Hands the commands to Paper as Brigadier nodes: the client colours the arguments and refuses a wrong value
 * before sending it, and a player is a vanilla selector. The messages are written in MiniMessage.
 * <p>
 * From the console: {@code give 3}, {@code give 99} (refused by Brigadier), {@code echo true hello world},
 * {@code pt add late} (answers after {@code minecraft:reload}), {@code pt remove give}, {@code give 3}.
 * </p>
 */
public final class PaperTestPlugin extends JavaPlugin {

    private CommandManager<CommandSender> commands;

    @Override
    public void onEnable() {
        // Register in onEnable: Paper builds its command tree once the plugins are enabled
        // Brigadier nodes, and the texts in MiniMessage
        commands = BukkitCommands.builder(this)
                .install(Brigadier.addon())
                .install(Adventure.miniMessage())
                .messages(MessageSource.of(Map.of(
                        MessageKeys.NO_PERMISSION.id(), "<red>You need <b>{permission}</b>.</red>",
                        MessageKeys.REQUIREMENT_FAILED.id(), "<red>You cannot do this here.</red>")))
                .build();

        Parameter<Integer> amount = Parameter.required("amount", ArgumentTypes.integer(1, 64));
        commands.register(Command.<CommandSender>named("give")
                .description("Gives an amount")
                .argument(amount)
                .executes(context -> getLogger().info("give ran with " + context.get(amount)))
                .build());

        Parameter<Boolean> loud = Parameter.required("loud", Boolean.class);
        Parameter<String> text = Parameter.required("text", String.class).asGreedy();
        commands.register(Command.<CommandSender>named("echo")
                .argument(loud)
                .argument(text)
                .executes(context -> getLogger().info((context.get(loud) ? "ECHO " : "echo ") + context.get(text)))
                .build());

        Parameter<Player> target = Parameter.required("target", Player.class);
        commands.register(Command.<CommandSender>named("locate")
                .permission("papertest.locate")
                .argument(target)
                .executes(context -> context.sender().sendMessage(context.get(target).getLocation().toString()))
                .build());

        Parameter<String> action = Parameter.required("action", ArgumentTypes.choice("add", "remove", "removeall"));
        Parameter<String> label = Parameter.optional("label", String.class, "");
        commands.register(Command.<CommandSender>named("pt")
                .permission("papertest.admin")
                .argument(action)
                .argument(label)
                .executes(context -> control(context.get(action), context.get(label)))
                .build());
    }

    private void control(String action, String label) {
        switch (action) {
            case "add" -> commands.register(Command.<CommandSender>named(label)
                    .executes(context -> getLogger().info(label + " ran"))
                    .build());
            case "remove" -> commands.unregister(label);
            default -> commands.unregisterAll();
        }
        getLogger().info("pt " + action + " " + label + " done");
    }

    @Override
    public void onDisable() {
        commands.unregisterAll();
    }
}
