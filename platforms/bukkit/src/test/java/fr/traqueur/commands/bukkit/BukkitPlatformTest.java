package fr.traqueur.commands.bukkit;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.requirement.Requirement;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** What the platform suite does not cover: the command map, the Bukkit types and texts. */
class BukkitPlatformTest {

    private final BukkitServer server = new BukkitServer();
    private final CommandManager<CommandSender> commands = CommandManager.builder(server.platform(Runnable::run)).build();
    private final List<String> runs = new ArrayList<>();

    @AfterEach
    void unregister() {
        commands.unregisterAll();
    }

    @Test
    void theCommandAnswersUnderItsNamespacedLabelsUntilUnregistered() {
        commands.register(Command.<CommandSender>named("heal").aliases("h").executes(context -> runs.add(context.label())).build());

        server.map.dispatch(server.console(), "testplugin:heal");
        server.map.dispatch(server.console(), "testplugin:h");
        assertEquals(List.of("heal", "h"), runs);

        commands.unregister("heal");
        assertNull(server.map.getCommand("heal"));
        assertNull(server.map.getCommand("testplugin:heal"));
        assertNull(server.map.getCommand("h"));
        assertNull(server.map.getCommand("testplugin:h"));
    }

    @Test
    void aLabelKeptByItsHolderLeavesTheNamespacedLabelToTheCommand() {
        org.bukkit.command.Command foreign = server.registerForeign("spawn");
        commands.register(Command.<CommandSender>named("spawn").executes(context -> runs.add("ours")).build());

        assertSame(foreign, server.map.getCommand("spawn"));
        server.map.dispatch(server.console(), "testplugin:spawn");
        assertEquals(List.of("ours"), runs);
    }

    @Test
    void aTakenLabelLeavesItsHolderUnderItsNamespaceAndComesBackWithItsLabel() {
        org.bukkit.command.Command foreign = server.registerForeign("spawn");
        commands.register(Command.<CommandSender>named("spawn").takeOverLabel().executes(context -> runs.add("ours")).build());

        assertSame(foreign, server.map.getCommand("other:spawn"));
        assertEquals("other:spawn", foreign.getLabel());

        commands.unregister("spawn");
        assertSame(foreign, server.map.getCommand("spawn"));
        assertEquals("spawn", foreign.getLabel());
    }

    @Test
    void theCommandIsHiddenFromTheSendersWhoCannotUseIt() {
        commands.register(Command.<CommandSender>named("ban").permission("test.ban").executes(context -> {
        }).build());
        org.bukkit.command.Command ban = server.map.getCommand("ban");

        assertFalse(ban.testPermissionSilent(server.player("guest")));
        assertTrue(ban.testPermissionSilent(server.player("moderator", "test.ban")));
    }

    @Test
    void aPlayerParameterIsFoundByItsExactName() {
        Player bob = server.player("Bob");
        when(server.server.getPlayerExact("Bob")).thenReturn(bob);
        commands.register(Command.<CommandSender>named("heal")
                .argument("target", Player.class)
                .executes(context -> runs.add(context.<Player>get("target").getName()))
                .build());
        Player alice = server.player("alice");
        when(alice.canSee(bob)).thenReturn(true);

        server.map.dispatch(alice, "heal Bob");
        server.map.dispatch(alice, "heal nobody");

        assertEquals(List.of("Bob"), runs);
        assertEquals(List.of("No player named 'nobody' is online."), server.messages(alice));
    }

    @Test
    void aWorldParameterIsSuggestedAndFound() {
        World nether = mock(World.class);
        when(nether.getName()).thenReturn("world_nether");
        when(server.server.getWorlds()).thenReturn(List.of(nether));
        when(server.server.getWorld("world_nether")).thenReturn(nether);
        commands.register(Command.<CommandSender>named("go")
                .argument("world", World.class)
                .executes(context -> runs.add(context.<World>get("world").getName()))
                .build());

        assertEquals(List.of("world_nether"), server.map.tabComplete(server.console(), "go world_"));
        server.map.dispatch(server.console(), "go world_nether");
        assertEquals(List.of("world_nether"), runs);
    }

    @Test
    void theMessagesSayWhichSenderTheCommandNeeds() {
        commands.register(Command.<CommandSender>named("fly").senderType(Player.class).executes(context -> {
        }).build());
        CommandSender console = server.console();

        server.map.dispatch(console, "fly");

        assertEquals(List.of("Only a player can use this command."), server.messages(console));
    }

    @Test
    void theColourCodesOfThePlainTextsAreTranslated() {
        CommandManager<CommandSender> coloured = CommandManager.builder(server.platform(Runnable::run))
                .messages((key, locale) -> java.util.Optional.of("&cDenied"))
                .build();
        coloured.register(Command.<CommandSender>named("vault")
                .requires(Requirement.of(sender -> false, BukkitMessageKeys.REQUIREMENT_WORLD.message()))
                .executes(context -> {
                })
                .build());
        Player alice = server.player("alice");

        server.map.dispatch(alice, "vault");
        coloured.unregisterAll();

        assertEquals(List.of("\u00a7cDenied"), server.messages(alice));
    }

    @Test
    void thePlayerLocaleIsReadFromTheClient() {
        Player alice = server.player("alice");
        when(alice.getLocale()).thenReturn("fr_fr");

        assertEquals(Locale.forLanguageTag("fr-FR"), server.platform(Runnable::run).senders().locale(alice));
        assertEquals(Locale.ROOT, server.platform(Runnable::run).senders().locale(server.console()));
    }
}
