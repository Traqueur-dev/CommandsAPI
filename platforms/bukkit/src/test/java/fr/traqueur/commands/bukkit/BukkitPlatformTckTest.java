package fr.traqueur.commands.bukkit;

import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.tck.PlatformTck;
import fr.traqueur.commands.tck.TckHarness;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The platform suite, run through a real {@link org.bukkit.command.SimpleCommandMap}. */
class BukkitPlatformTckTest extends PlatformTck<CommandSender> {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();

    @AfterEach
    void stopPool() {
        pool.shutdownNow();
    }

    @Override
    protected TckHarness<CommandSender> createHarness() {
        BukkitServer server = new BukkitServer();
        BukkitPlatform platform = server.platform(pool);
        return new TckHarness<>() {
            @Override
            public Platform<CommandSender> platform() {
                return platform;
            }

            @Override
            public CommandSender player(String name, String... permissions) {
                return server.player(name, permissions);
            }

            @Override
            public CommandSender console() {
                return server.console();
            }

            @Override
            public Class<? extends CommandSender> playerType() {
                return Player.class;
            }

            @Override
            public List<String> messages(CommandSender sender) {
                return server.messages(sender);
            }

            @Override
            public void execute(CommandSender sender, String commandLine) {
                server.map.dispatch(sender, commandLine);
            }

            @Override
            public List<String> suggest(CommandSender sender, String commandLine) {
                List<String> suggestions = server.map.tabComplete(sender, commandLine);
                return suggestions == null ? List.of() : suggestions;
            }

            @Override
            public boolean isRegistered(String label) {
                return server.map.getCommand(label) != null;
            }

            @Override
            public void registerForeignCommand(String label) {
                server.registerForeign(label);
            }

            @Override
            public boolean runsForeignCommand(String label) {
                return server.runsForeign(label);
            }

            @Override
            public void awaitAsync() throws InterruptedException {
                try {
                    pool.submit(() -> {
                    }).get();
                } catch (ExecutionException e) {
                    throw new IllegalStateException(e);
                }
            }
        };
    }
}
