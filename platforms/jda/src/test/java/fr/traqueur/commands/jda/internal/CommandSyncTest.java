package fr.traqueur.commands.jda.internal;

import fr.traqueur.commands.spi.PlatformLogger;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandSyncTest {

    private final List<Runnable> pending = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private final List<SlashCommandData> wanted = new ArrayList<>();
    private final Store store = new Store();
    private final CommandSync sync = new CommandSync(store, () -> List.copyOf(wanted), pending::add, new PlatformLogger() {
        @Override
        public void warn(String message) {
            errors.add(message);
        }

        @Override
        public void error(String message, Throwable cause) {
            errors.add(message + ": " + cause.getMessage());
        }
    });

    @Test
    void theRequestsOfABurstGoInOne() {
        wanted.add(Commands.slash("a", "A"));
        sync.request();
        wanted.add(Commands.slash("b", "B"));
        sync.request();
        sync.request();

        assertEquals(1, pending.size());
        pending.removeFirst().run();

        assertEquals(1, store.reads);
        assertEquals(List.of(List.of("a", "b")), store.written);
    }

    @Test
    void aFailedRequestIsReportedAndTheNextOneReadsDiscordAgain() {
        wanted.add(Commands.slash("a", "A"));
        store.fail = true;
        sync.request();
        pending.removeFirst().run();

        assertEquals(1, errors.size());
        assertEquals(List.of(), store.written);

        store.fail = false;
        sync.request();
        pending.removeFirst().run();
        sync.request();
        pending.removeFirst().run();

        assertEquals(2, store.reads);
        assertEquals(List.of(List.of("a")), store.written);
    }

    private static final class Store implements CommandStore {

        private final List<List<String>> written = new ArrayList<>();
        private List<SlashCommandData> remote = List.of();
        private int reads;
        private boolean fail;

        @Override
        public CompletableFuture<List<SlashCommandData>> slashCommands() {
            reads++;
            return CompletableFuture.completedFuture(remote);
        }

        @Override
        public CompletableFuture<Void> replaceSlashCommands(List<SlashCommandData> commands) {
            if (fail) {
                return CompletableFuture.failedFuture(new IllegalStateException("rate limited"));
            }
            remote = List.copyOf(commands);
            written.add(commands.stream().map(SlashCommandData::getName).toList());
            return CompletableFuture.completedFuture(null);
        }
    }
}
