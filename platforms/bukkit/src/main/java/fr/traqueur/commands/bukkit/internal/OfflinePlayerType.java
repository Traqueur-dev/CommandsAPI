package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.bukkit.BukkitMessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * A player who has played on the server, by name, ignoring case. The name is never looked up on the Mojang
 * servers: the players known to the server are read, and kept for a few seconds, as reading them reads the disk.
 */
public final class OfflinePlayerType implements ArgumentType<CommandSender, OfflinePlayer> {

    private static final long KEPT_FOR_NANOS = 5_000_000_000L;

    private final Supplier<Server> server;
    private final LongSupplier clock;
    private volatile Map<String, OfflinePlayer> known = Map.of();
    private volatile long readAt;
    private volatile boolean read;

    /**
     * Creates the type.
     *
     * @param server the server the players played on
     */
    public OfflinePlayerType(Supplier<Server> server) {
        this(server, System::nanoTime);
    }

    OfflinePlayerType(Supplier<Server> server, LongSupplier clock) {
        this.server = server;
        this.clock = clock;
    }

    @Override
    public Class<OfflinePlayer> valueType() {
        return OfflinePlayer.class;
    }

    @Override
    public ParseResult<OfflinePlayer> parse(CommandSender sender, String input) {
        Player online = server.get().getPlayerExact(input);
        if (online != null) {
            return ParseResult.success(online);
        }
        OfflinePlayer player = known().get(input.toLowerCase(Locale.ROOT));
        if (player == null) {
            return ParseResult.failure(BukkitMessageKeys.PLAYER_UNKNOWN, input);
        }
        return ParseResult.success(player);
    }

    @Override
    public List<Suggestion> suggest(CommandSender sender, String input) {
        return known().values().stream().map(player -> Suggestion.of(player.getName())).toList();
    }

    private Map<String, OfflinePlayer> known() {
        long now = clock.getAsLong();
        if (!read || now - readAt > KEPT_FOR_NANOS) {
            known = Arrays.stream(server.get().getOfflinePlayers())
                    .filter(player -> player.getName() != null)
                    .collect(Collectors.toUnmodifiableMap(player -> Objects.requireNonNull(player.getName())
                            .toLowerCase(Locale.ROOT), Function.identity(), (first, second) -> first));
            readAt = now;
            read = true;
        }
        return known;
    }
}
