package fr.traqueur.commands.tck.memory;

import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.tck.PlatformTck;
import fr.traqueur.commands.tck.TckHarness;
import org.junit.jupiter.api.AfterEach;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** The suite on the in-memory platform: it checks the core pipeline, and the suite itself. */
class MemoryPlatformTest extends PlatformTck<MemorySender> {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();

    @AfterEach
    void stopPool() {
        pool.shutdownNow();
    }

    @Override
    protected TckHarness<MemorySender> createHarness() {
        MemoryHost host = new MemoryHost();
        MemoryPlatform platform = new MemoryPlatform(host, pool);
        return new TckHarness<>() {
            @Override
            public Platform<MemorySender> platform() {
                return platform;
            }

            @Override
            public MemorySender player(String name, String... permissions) {
                return new MemorySender.Player(name, Set.of(permissions));
            }

            @Override
            public MemorySender console() {
                return new MemorySender.Console();
            }

            @Override
            public Class<? extends MemorySender> playerType() {
                return MemorySender.Player.class;
            }

            @Override
            public List<String> messages(MemorySender sender) {
                return sender.received();
            }

            @Override
            public void execute(MemorySender sender, String commandLine) {
                host.execute(sender, commandLine);
            }

            @Override
            public List<String> suggest(MemorySender sender, String commandLine) {
                return host.complete(sender, commandLine);
            }

            @Override
            public boolean isRegistered(String label) {
                return host.get(label).isPresent();
            }

            @Override
            public void registerForeignCommand(String label) {
                host.put(label, MemoryHost.FOREIGN);
            }

            @Override
            public boolean runsForeignCommand(String label) {
                return host.get(label).filter(MemoryHost.FOREIGN::equals).isPresent();
            }

            @Override
            public void awaitAsync() throws InterruptedException {
                try {
                    Future<?> barrier = pool.submit(() -> {
                    });
                    barrier.get();
                } catch (java.util.concurrent.ExecutionException e) {
                    throw new IllegalStateException(e);
                }
            }
        };
    }
}
