package fr.traqueur.commands.bukkit;

import fr.traqueur.commands.bukkit.internal.CommandMapAccess;
import fr.traqueur.commands.spi.ExecutionScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.logging.Logger;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A Bukkit server reduced to a real command map, a plugin and mocked senders that keep their messages. */
final class BukkitServer {

    final SimpleCommandMap map = new SimpleCommandMap(mock(Server.class));
    final Plugin plugin = mock(Plugin.class);
    final Server server = mock(Server.class);
    private final Map<CommandSender, List<String>> received = new HashMap<>();
    private final Map<String, Command> foreign = new HashMap<>();

    static {
        // The command map times each command through Bukkit.getPluginManager(): it needs a server, set once.
        if (Bukkit.getServer() == null) {
            Server server = mock(Server.class);
            when(server.getLogger()).thenReturn(Logger.getLogger("Server"));
            when(server.getPluginManager()).thenReturn(mock(PluginManager.class));
            Bukkit.setServer(server);
        }
    }

    BukkitServer() {
        when(plugin.getName()).thenReturn("TestPlugin");
        when(plugin.getLogger()).thenReturn(Logger.getLogger("TestPlugin"));
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.getServer()).thenReturn(server);
    }

    BukkitPlatform platform(Executor executor) {
        return new BukkitPlatform(plugin, new CommandMapAccess(map), ExecutionScheduler.of(executor));
    }

    Player player(String name, String... permissions) {
        Player player = mock(Player.class);
        Set<String> granted = Set.of(permissions);
        when(player.getName()).thenReturn(name);
        when(player.getLocale()).thenReturn("en_us");
        when(player.hasPermission(anyString())).thenAnswer(call -> granted.contains(call.<String>getArgument(0)));
        keepMessages(player);
        return player;
    }

    ConsoleCommandSender console() {
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        when(console.hasPermission(anyString())).thenReturn(true);
        keepMessages(console);
        return console;
    }

    List<String> messages(CommandSender sender) {
        return received.getOrDefault(sender, List.of());
    }

    /** Registers a command of another plugin, which answers on its label and on {@code other:<label>}. */
    Command registerForeign(String label) {
        Command command = new Command(label) {
            @Override
            public boolean execute(CommandSender sender, String commandLabel, String[] args) {
                return true;
            }
        };
        foreign.put(label, command);
        map.register(label, "other", command);
        return command;
    }

    boolean runsForeign(String label) {
        return foreign.containsKey(label) && map.getCommand(label) == foreign.get(label);
    }

    private void keepMessages(CommandSender sender) {
        List<String> messages = new ArrayList<>();
        received.put(sender, messages);
        doAnswer(call -> messages.add(call.getArgument(0))).when(sender).sendMessage(anyString());
    }
}
