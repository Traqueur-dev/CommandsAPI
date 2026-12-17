package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.suggestion.Suggestion;
import org.bukkit.command.Command;
import org.bukkit.command.CommandException;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The Bukkit command standing for a root command of the library: it hands what it receives to the dispatcher.
 */
final class BridgeCommand extends Command implements PluginIdentifiableCommand {

    private final Plugin plugin;
    private final Dispatcher<CommandSender> dispatcher;

    BridgeCommand(CommandNode<CommandSender> root, Plugin plugin, Dispatcher<CommandSender> dispatcher) {
        super(root.name(), root.description(), "/" + root.name(), new ArrayList<>(root.aliases()));
        this.plugin = plugin;
        this.dispatcher = dispatcher;
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] arguments) {
        if (!plugin.isEnabled()) {
            throw new CommandException("Cannot run the command '" + label + "': " + plugin.getName() + " is disabled");
        }
        dispatcher.dispatch(sender, CommandInput.tokens(plain(label), Arrays.asList(arguments)));
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] arguments) {
        return dispatcher.suggest(sender, new CommandInput.Tokens(plain(alias), Arrays.asList(arguments))).stream()
                .map(Suggestion::text)
                .toList();
    }

    /** Hides the command from the senders who cannot use it: the server asks before sending the command tree. */
    @Override
    public boolean testPermissionSilent(CommandSender sender) {
        return dispatcher.isVisible(sender, List.of(getName()));
    }

    @Override
    public Plugin getPlugin() {
        return plugin;
    }

    /** The label without its namespace: the command map only sends this command the labels that name it. */
    private static String plain(String label) {
        return label.substring(label.lastIndexOf(':') + 1);
    }
}
