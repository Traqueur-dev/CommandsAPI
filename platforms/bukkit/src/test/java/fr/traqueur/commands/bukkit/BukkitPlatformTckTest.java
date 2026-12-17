package fr.traqueur.commands.bukkit;

import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.tck.PlatformTck;
import fr.traqueur.commands.tck.TckHarness;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The platform suite on a MockBukkit server: commands run and complete through its command map. */
class BukkitPlatformTckTest extends PlatformTck<CommandSender> {

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Override
    protected TckHarness<CommandSender> createHarness() {
        ServerMock server = MockBukkit.mock();
        Plugin plugin = MockBukkit.createMockPlugin("TestPlugin");
        BukkitPlatform platform = new BukkitPlatform(plugin);
        Inbox inbox = new Inbox();
        Map<String, Command> foreign = new HashMap<>();
        return new TckHarness<>() {
            @Override
            public Platform<CommandSender> platform() {
                return platform;
            }

            @Override
            public CommandSender player(String name, String... permissions) {
                PlayerMock player = server.addPlayer(name);
                for (String permission : permissions) {
                    player.addAttachment(plugin, permission, true);
                }
                return player;
            }

            @Override
            public CommandSender console() {
                return server.getConsoleSender();
            }

            @Override
            public Class<? extends CommandSender> playerType() {
                return Player.class;
            }

            @Override
            public List<String> messages(CommandSender sender) {
                return inbox.of(sender);
            }

            @Override
            public void execute(CommandSender sender, String commandLine) {
                server.getCommandMap().dispatch(sender, commandLine);
            }

            @Override
            public List<String> suggest(CommandSender sender, String commandLine) {
                List<String> suggestions = server.getCommandMap().tabComplete(sender, commandLine);
                return suggestions == null ? List.of() : suggestions;
            }

            @Override
            public boolean isRegistered(String label) {
                return server.getCommandMap().getCommand(label) != null;
            }

            @Override
            public void registerForeignCommand(String label) {
                Command command = ForeignCommand.register(server, label);
                foreign.put(label, command);
            }

            @Override
            public boolean runsForeignCommand(String label) {
                return foreign.containsKey(label) && server.getCommandMap().getCommand(label) == foreign.get(label);
            }

            @Override
            public void awaitAsync() {
                server.getScheduler().waitAsyncTasksFinished();
            }
        };
    }
}
