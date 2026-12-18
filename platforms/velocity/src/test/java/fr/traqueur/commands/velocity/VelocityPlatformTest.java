package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.proxy.server.ServerInfo;
import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.command.Command;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** What the platform suite does not cover: Velocity's labels, types, requirement and messages. */
class VelocityPlatformTest {

    private final Proxy proxy = new Proxy();
    private final CommandManager<CommandSource> commands = CommandManager.builder(proxy.platform()).build();
    private final List<String> runs = new ArrayList<>();
    private final TestSource console = new TestSource.Console();

    @AfterEach
    void stopProxy() {
        commands.unregisterAll();
        proxy.pool.shutdownNow();
    }

    @Test
    void theCommandBelongsToThePlugin() {
        commands.register(Command.<CommandSource>named("hub").aliases("lobby").executes(context -> {
        }).build());

        assertSame(proxy.plugin, proxy.commands.getCommandMeta("hub").getPlugin());
        assertSame(proxy.commands.getCommandMeta("hub"), proxy.commands.getCommandMeta("lobby"));
    }

    @Test
    void aLabelInUseIsLeftOutAndTheOthersAreRegistered() {
        com.velocitypowered.api.command.Command foreign = proxy.registerForeign("hub");
        commands.register(Command.<CommandSource>named("hub").aliases("lobby")
                .executes(context -> runs.add(context.label())).build());

        assertTrue(proxy.commands.runs("hub", foreign));
        proxy.execute(console, "lobby");
        assertEquals(List.of("lobby"), runs);

        commands.unregister("hub");
        assertTrue(proxy.commands.runs("hub", foreign));
        assertFalse(proxy.commands.hasCommand("lobby"));
    }

    @Test
    void aTakenLabelStaysFreeOnceTheCommandIsUnregistered() {
        proxy.registerForeign("hub");
        commands.register(Command.<CommandSource>named("hub").takeOverLabel().executes(context -> runs.add("ours")).build());

        proxy.execute(console, "hub");
        commands.unregister("hub");

        assertEquals(List.of("ours"), runs);
        assertFalse(proxy.commands.hasCommand("hub"));
    }

    @Test
    void aPlayerParameterIsAConnectedPlayer() {
        Player bob = player("Bob");
        when(proxy.server.getPlayer("bob")).thenReturn(Optional.of(bob));
        when(proxy.server.getAllPlayers()).thenReturn(List.of(bob));
        commands.register(Command.<CommandSource>named("msg")
                .argument("target", Player.class)
                .executes(context -> runs.add(context.<Player>get("target").getUsername()))
                .build());

        proxy.execute(console, "msg bob");
        proxy.execute(console, "msg nobody");

        assertEquals(List.of("Bob"), runs);
        assertEquals(List.of("No player named 'nobody' is online."), console.messages());
        assertEquals(List.of("Bob"), proxy.commands.offerSuggestions(console, "msg b").join());
    }

    @Test
    void aServerParameterIsABackendServer() {
        RegisteredServer lobby = server("lobby");
        when(proxy.server.getServer("lobby")).thenReturn(Optional.of(lobby));
        when(proxy.server.getAllServers()).thenReturn(List.of(lobby));
        commands.register(Command.<CommandSource>named("send")
                .argument("server", RegisteredServer.class)
                .executes(context -> runs.add(context.<RegisteredServer>get("server").getServerInfo().getName()))
                .build());

        proxy.execute(console, "send lobby");
        proxy.execute(console, "send nowhere");

        assertEquals(List.of("lobby"), runs);
        assertEquals(List.of("No server is named 'nowhere'."), console.messages());
        assertEquals(List.of("lobby"), proxy.commands.offerSuggestions(console, "send ").join());
    }

    @Test
    void theServerRequirementWantsAPlayerOnTheServer() {
        RegisteredServer lobby = server("lobby");
        Player onLobby = player("alice");
        ServerConnection connection = mock(ServerConnection.class);
        ServerInfo info = lobby.getServerInfo();
        when(connection.getServerInfo()).thenReturn(info);
        when(onLobby.getCurrentServer()).thenReturn(Optional.of(connection));
        Player elsewhere = player("bob");
        when(elsewhere.getCurrentServer()).thenReturn(Optional.empty());
        var onServer = VelocityRequirements.onServer("Lobby");

        assertTrue(onServer.test(onLobby));
        assertFalse(onServer.test(elsewhere));
        assertFalse(onServer.test(console));
        assertEquals(VelocityMessageKeys.REQUIREMENT_SERVER.with("server", "Lobby"), onServer.failure(console));
    }

    @Test
    void theMessagesSayWhichSenderTheCommandNeeds() {
        commands.register(Command.<CommandSource>named("hub").senderType(Player.class).executes(context -> {
        }).build());

        proxy.execute(console, "hub");

        assertEquals(List.of("Only a player can use this command."), console.messages());
    }

    @Test
    void theColourCodesOfThePlainTextsBecomeColours() {
        CommandManager<CommandSource> coloured = CommandManager.builder(proxy.platform())
                .messages((key, locale) -> Optional.of("&cDenied"))
                .build();
        coloured.register(Command.<CommandSource>named("vault").permission("vault.open").executes(context -> {
        }).build());
        TestSource guest = new TestSource.Player(Set.of());

        proxy.execute(guest, "vault");
        coloured.unregisterAll();

        assertEquals(List.of("Denied"), guest.messages());
        assertEquals(NamedTextColor.RED, guest.components().getFirst().children().isEmpty()
                ? guest.components().getFirst().color()
                : guest.components().getFirst().children().getFirst().color());
    }

    @Test
    void thePlayerLocaleIsTheClientOne() {
        Player alice = player("alice");
        when(alice.getEffectiveLocale()).thenReturn(Locale.FRANCE);

        assertEquals(Locale.FRANCE, proxy.platform().senders().locale(alice));
        assertEquals(Locale.ROOT, proxy.platform().senders().locale(console));
    }

    @Test
    void anAsynchronousCommandRunsOnTheSchedulerOfTheProxy() {
        List<String> threads = new java.util.concurrent.CopyOnWriteArrayList<>();
        commands.register(Command.<CommandSource>named("backup").async()
                .executes(context -> threads.add(Thread.currentThread().getName()))
                .build());

        proxy.execute(console, "backup");
        proxy.awaitAsync();

        assertEquals(1, threads.size());
        assertNotEquals(Thread.currentThread().getName(), threads.getFirst());
    }

    private static Player player(String name) {
        Player player = mock(Player.class);
        when(player.getUsername()).thenReturn(name);
        return player;
    }

    private static RegisteredServer server(String name) {
        RegisteredServer server = mock(RegisteredServer.class);
        when(server.getServerInfo()).thenReturn(new ServerInfo(name, InetSocketAddress.createUnresolved("localhost", 25566)));
        return server;
    }
}
