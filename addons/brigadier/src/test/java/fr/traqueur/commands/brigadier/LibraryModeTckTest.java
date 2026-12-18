package fr.traqueur.commands.brigadier;

import fr.traqueur.commands.CommandManagerBuilder;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.tck.PlatformTck;
import fr.traqueur.commands.tck.TckHarness;
import org.junit.jupiter.api.AfterEach;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The platform suite through a real Brigadier dispatcher, in {@link MessageMode#LIBRARY}: the library answers
 * every failure with its messages, as on a command map, so every scenario holds.
 */
class LibraryModeTckTest extends PlatformTck<Sender> {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();

    @AfterEach
    void stopPool() {
        pool.shutdownNow();
    }

    @Override
    protected TckHarness<Sender> createHarness() {
        BrigadierHost host = new BrigadierHost();
        HostPlatform platform = new HostPlatform(host, pool);
        Map<String, com.mojang.brigadier.tree.CommandNode<Source>> foreign = new HashMap<>();
        return new TckHarness<>() {
            @Override
            public Platform<Sender> platform() {
                return platform;
            }

            @Override
            public CommandManagerBuilder<Sender> configure(CommandManagerBuilder<Sender> builder) {
                return builder.install(Brigadier.addon(MessageMode.LIBRARY));
            }

            @Override
            public Sender player(String name, String... permissions) {
                return new Sender.Player(permissions);
            }

            @Override
            public Sender console() {
                return new Sender.Console();
            }

            @Override
            public Class<? extends Sender> playerType() {
                return Sender.Player.class;
            }

            @Override
            public List<String> messages(Sender sender) {
                return sender.received();
            }

            @Override
            public void execute(Sender sender, String commandLine) {
                host.execute(sender, commandLine);
            }

            @Override
            public List<String> suggest(Sender sender, String commandLine) {
                return host.suggest(sender, commandLine);
            }

            @Override
            public boolean isRegistered(String label) {
                return host.has(label);
            }

            @Override
            public void registerForeignCommand(String label) {
                foreign.put(label, host.registerForeign(label));
            }

            @Override
            public boolean runsForeignCommand(String label) {
                return foreign.containsKey(label)
                        && host.runs(label, foreign.get(label));
            }

            @Override
            public void awaitAsync() throws InterruptedException {
                try {
                    pool.submit(() -> {
                    }).get();
                } catch (java.util.concurrent.ExecutionException e) {
                    throw new IllegalStateException(e);
                }
            }
        };
    }
}
