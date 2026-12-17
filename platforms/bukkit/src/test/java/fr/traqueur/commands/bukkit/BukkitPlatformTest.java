package fr.traqueur.commands.bukkit;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.requirement.Requirement;
import org.bukkit.World;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the platform suite does not cover: the command map, the Bukkit types and texts. */
class BukkitPlatformTest {

    private final List<String> runs = new ArrayList<>();
    private final Inbox inbox = new Inbox();
    private ServerMock server;
    private Plugin plugin;
    private CommandMap map;
    private CommandManager<CommandSender> commands;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin("TestPlugin");
        map = server.getCommandMap();
        commands = BukkitCommands.create(plugin);
    }

    @AfterEach
    void stopServer() {
        commands.unregisterAll();
        MockBukkit.unmock();
    }

    @Test
    void theCommandAnswersUnderItsNamespacedLabelsUntilUnregistered() {
        commands.register(Command.<CommandSender>named("heal").aliases("h").executes(context -> runs.add(context.label())).build());

        map.dispatch(server.getConsoleSender(), "testplugin:heal");
        map.dispatch(server.getConsoleSender(), "testplugin:h");
        assertEquals(List.of("heal", "h"), runs);

        commands.unregister("heal");
        assertNull(map.getCommand("heal"));
        assertNull(map.getCommand("testplugin:heal"));
        assertNull(map.getCommand("h"));
        assertNull(map.getCommand("testplugin:h"));
    }

    @Test
    void aLabelKeptByItsHolderLeavesTheNamespacedLabelToTheCommand() {
        org.bukkit.command.Command foreign = ForeignCommand.register(server, "spawn");
        commands.register(Command.<CommandSender>named("spawn").executes(context -> runs.add("ours")).build());

        assertSame(foreign, map.getCommand("spawn"));
        map.dispatch(server.getConsoleSender(), "testplugin:spawn");
        assertEquals(List.of("ours"), runs);
    }

    @Test
    void aTakenLabelLeavesItsHolderUnderItsNamespaceAndComesBackWithItsLabel() {
        org.bukkit.command.Command foreign = ForeignCommand.register(server, "spawn");
        commands.register(Command.<CommandSender>named("spawn").takeOverLabel().executes(context -> runs.add("ours")).build());

        assertSame(foreign, map.getCommand("other:spawn"));
        assertEquals("other:spawn", foreign.getLabel());

        commands.unregister("spawn");
        assertSame(foreign, map.getCommand("spawn"));
        assertEquals("spawn", foreign.getLabel());
    }

    @Test
    void theCommandIsHiddenFromTheSendersWhoCannotUseIt() {
        commands.register(Command.<CommandSender>named("ban").permission("test.ban").executes(context -> {
        }).build());
        org.bukkit.command.Command ban = map.getCommand("ban");
        PlayerMock moderator = server.addPlayer("moderator");
        moderator.addAttachment(plugin, "test.ban", true);

        assertFalse(ban.testPermissionSilent(server.addPlayer("guest")));
        assertTrue(ban.testPermissionSilent(moderator));
    }

    @Test
    void aPlayerParameterIsAnOnlinePlayerTheSenderCanSee() {
        server.addPlayer("Bob");
        PlayerMock hidden = server.addPlayer("Ghost");
        commands.register(Command.<CommandSender>named("heal")
                .argument("target", Player.class)
                .executes(context -> runs.add(context.<Player>get("target").getName()))
                .build());
        PlayerMock alice = server.addPlayer("alice");
        alice.hidePlayer(plugin, hidden);

        map.dispatch(alice, "heal Bob");
        map.dispatch(alice, "heal Ghost");

        assertEquals(List.of("Bob"), runs);
        assertEquals(List.of("No player named 'Ghost' is online."), inbox.of(alice));
        assertEquals(List.of("Bob", "alice"), map.tabComplete(alice, "heal "));
    }

    @Test
    void anOfflinePlayerParameterIsAPlayerWhoPlayedOnTheServer() {
        server.addPlayer("Steve").disconnect();
        commands.register(Command.<CommandSender>named("seen")
                .argument("player", org.bukkit.OfflinePlayer.class)
                .executes(context -> runs.add(context.<org.bukkit.OfflinePlayer>get("player").getName()))
                .build());
        CommandSender console = server.getConsoleSender();

        map.dispatch(console, "seen steve");
        map.dispatch(console, "seen Herobrine");

        assertEquals(List.of("Steve"), runs);
        assertEquals(List.of("No player named 'Herobrine' has played on this server."), inbox.of(console));
    }

    @Test
    void aWorldParameterIsSuggestedAndFound() {
        server.addSimpleWorld("world_nether");
        commands.register(Command.<CommandSender>named("go")
                .argument("world", World.class)
                .executes(context -> runs.add(context.<World>get("world").getName()))
                .build());

        assertEquals(List.of("world_nether"), map.tabComplete(server.getConsoleSender(), "go world_"));
        map.dispatch(server.getConsoleSender(), "go world_nether");
        assertEquals(List.of("world_nether"), runs);
    }

    @Test
    void theMessagesSayWhichSenderTheCommandNeeds() {
        commands.register(Command.<CommandSender>named("fly").senderType(Player.class).executes(context -> {
        }).build());
        CommandSender console = server.getConsoleSender();

        map.dispatch(console, "fly");

        assertEquals(List.of("Only a player can use this command."), inbox.of(console));
    }

    @Test
    void theColourCodesOfThePlainTextsAreTranslated() {
        CommandManager<CommandSender> coloured = BukkitCommands.builder(plugin)
                .messages((key, locale) -> Optional.of("&cDenied"))
                .build();
        coloured.register(Command.<CommandSender>named("vault")
                .requires(Requirement.of(sender -> false, BukkitMessageKeys.REQUIREMENT_WORLD.message()))
                .executes(context -> {
                })
                .build());
        PlayerMock alice = server.addPlayer("alice");

        map.dispatch(alice, "vault");
        coloured.unregisterAll();

        assertEquals(List.of("\u00a7cDenied"), inbox.of(alice));
    }

    @Test
    void thePlayerLocaleIsReadFromTheClient() {
        PlayerMock alice = server.addPlayer("alice");
        alice.setLocale(Locale.FRANCE);
        BukkitPlatform platform = new BukkitPlatform(plugin);

        assertEquals(Locale.forLanguageTag("fr-FR"), platform.senders().locale(alice));
        assertEquals(Locale.ROOT, platform.senders().locale(server.getConsoleSender()));
    }

    @Test
    void anAsynchronousCommandRunsOnTheSchedulerOfTheServer() {
        List<String> threads = new java.util.concurrent.CopyOnWriteArrayList<>();
        String caller = Thread.currentThread().getName();
        commands.register(Command.<CommandSender>named("backup").async()
                .executes(context -> threads.add(Thread.currentThread().getName()))
                .build());

        map.dispatch(server.getConsoleSender(), "backup");
        server.getScheduler().waitAsyncTasksFinished();

        assertEquals(1, threads.size());
        assertFalse(threads.getFirst().equals(caller));
    }
}
