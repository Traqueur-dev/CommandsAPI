package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.bukkit.BukkitMessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BukkitTypesTest {

    private ServerMock server;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void theKnownPlayersAreReadAgainAfterAFewSeconds() {
        server.addPlayer("Steve").disconnect();
        AtomicLong clock = new AtomicLong();
        OfflinePlayerType type = new OfflinePlayerType(() -> server, clock::get);
        var console = server.getConsoleSender();

        assertEquals(List.of(Suggestion.of("Steve")), type.suggest(console, ""));
        server.addPlayer("Alex").disconnect();
        assertEquals(ParseResult.failure(BukkitMessageKeys.PLAYER_UNKNOWN, "alex"), type.parse(console, "alex"));

        clock.set(6_000_000_000L);
        assertEquals("Alex", ((ParseResult.Success<OfflinePlayer>) type.parse(console, "alex")).value().getName());
    }

    @Test
    void aWorldThatIsNotLoadedIsNotFound() {
        WorldType type = new WorldType(() -> server);

        assertEquals(ParseResult.failure(BukkitMessageKeys.WORLD_NOT_FOUND, "nowhere"),
                type.parse(server.getConsoleSender(), "nowhere"));
    }
}
