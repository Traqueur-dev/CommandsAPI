package fr.traqueur.commands.jda.internal;

import fr.traqueur.commands.spi.PlatformLogger;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.utils.data.DataObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * Sends the slash commands to Discord, once the registrations settle and only when they changed.
 *
 * <p>Discord limits how often a bot creates commands. So a change waits a moment for the next ones, as when a bot
 * registers its commands at start-up, and the commands go in one request. Before the first one, the sync reads
 * what Discord has: a bot that restarts with the same commands sends nothing. The requests run one after
 * another.</p>
 */
public final class CommandSync {

    private final CommandStore store;
    private final Supplier<List<SlashCommandData>> wanted;
    private final Executor delay;
    private final PlatformLogger logger;

    private boolean scheduled;
    private CompletableFuture<Void> last = CompletableFuture.completedFuture(null);
    private volatile Map<String, Object> known;

    /**
     * Creates the sync.
     *
     * @param store  where the commands go
     * @param wanted the slash commands of the manager, at the time of the request
     * @param delay  runs a request after the delay that groups the changes
     * @param logger where to report a failed request
     */
    public CommandSync(CommandStore store, Supplier<List<SlashCommandData>> wanted, Executor delay,
                       PlatformLogger logger) {
        this.store = store;
        this.wanted = wanted;
        this.delay = delay;
        this.logger = logger;
    }

    /** Asks for the commands to be sent, after the delay. */
    public void request() {
        synchronized (this) {
            if (scheduled) {
                return;
            }
            scheduled = true;
        }
        delay.execute(this::send);
    }

    private void send() {
        synchronized (this) {
            scheduled = false;
            last = last.thenCompose(ignored -> push()).exceptionally(failure -> {
                known = null;
                logger.error("Could not send the slash commands to Discord", failure);
                return null;
            });
        }
    }

    private CompletableFuture<Void> push() {
        List<SlashCommandData> commands = wanted.get();
        Map<String, Object> target = canonical(commands);
        Map<String, Object> current = known;
        CompletableFuture<Map<String, Object>> remote = current != null
                ? CompletableFuture.completedFuture(current)
                : store.slashCommands().thenApply(CommandSync::canonical);
        return remote.thenCompose(existing -> {
            if (existing.equals(target)) {
                known = target;
                return CompletableFuture.completedFuture(null);
            }
            return store.replaceSlashCommands(commands).thenRun(() -> known = target);
        });
    }

    /** The commands by name, as plain JSON values: what Discord would store, whatever built them. */
    private static Map<String, Object> canonical(List<SlashCommandData> commands) {
        Map<String, Object> byName = new LinkedHashMap<>();
        for (SlashCommandData command : commands) {
            byName.put(command.getName(), DataObject.fromJson(command.toData().toJson()).toMap());
        }
        return byName;
    }
}
