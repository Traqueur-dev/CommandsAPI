package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.bukkit.BukkitMessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BukkitTypesTest {

    private final Server server = mock(Server.class);

    @Test
    void aPlayerHiddenFromTheSenderIsNeitherFoundNorSuggested() {
        Player shown = player("shown");
        Player hidden = player("hidden");
        doReturn(List.of(shown, hidden)).when(server).getOnlinePlayers();
        when(server.getPlayerExact("hidden")).thenReturn(hidden);
        Player viewer = mock(Player.class);
        when(viewer.canSee(shown)).thenReturn(true);
        PlayerType type = new PlayerType(() -> server);

        assertEquals(List.of(Suggestion.of("shown")), type.suggest(viewer, ""));
        assertEquals(ParseResult.failure(BukkitMessageKeys.PLAYER_NOT_FOUND, "hidden"), type.parse(viewer, "hidden"));
        assertEquals(ParseResult.success(hidden), type.parse(mock(CommandSender.class), "hidden"));
    }

    @Test
    void anOfflinePlayerIsFoundIgnoringCaseAndTheKnownPlayersAreKeptForAFewSeconds() {
        OfflinePlayer steve = mock(OfflinePlayer.class);
        when(steve.getName()).thenReturn("Steve");
        OfflinePlayer unnamed = mock(OfflinePlayer.class);
        when(server.getOfflinePlayers()).thenReturn(new OfflinePlayer[]{steve, unnamed});
        AtomicLong clock = new AtomicLong();
        OfflinePlayerType type = new OfflinePlayerType(() -> server, clock::get);
        CommandSender sender = mock(CommandSender.class);

        assertSame(steve, ((ParseResult.Success<OfflinePlayer>) type.parse(sender, "steve")).value());
        assertEquals(ParseResult.failure(BukkitMessageKeys.PLAYER_UNKNOWN, "herobrine"), type.parse(sender, "herobrine"));
        assertEquals(List.of(Suggestion.of("Steve")), type.suggest(sender, ""));
        verify(server, times(1)).getOfflinePlayers();

        clock.set(6_000_000_000L);
        type.parse(sender, "steve");
        verify(server, times(2)).getOfflinePlayers();
    }

    @Test
    void anOnlinePlayerIsFoundWithoutReadingTheKnownPlayers() {
        Player alex = player("Alex");
        when(server.getPlayerExact("Alex")).thenReturn(alex);

        new OfflinePlayerType(() -> server).parse(mock(CommandSender.class), "Alex");

        verify(server, times(0)).getOfflinePlayers();
    }

    private static Player player(String name) {
        Player player = mock(Player.class);
        when(player.getName()).thenReturn(name);
        return player;
    }
}
