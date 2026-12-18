package fr.traqueur.commands.bukkit.internal.paper;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.adventure.Adventure;
import fr.traqueur.commands.adventure.AudienceProvider;
import fr.traqueur.commands.bukkit.BukkitCommands;
import fr.traqueur.commands.bukkit.BukkitPlatform;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.message.MessageSource;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** addon-adventure on Paper, with the command map: the players receive the components. */
class PaperAdventureTest {

    private ServerMock server;
    private Plugin plugin;
    private CommandManager<CommandSender> commands;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin("TestPlugin");
        commands = BukkitCommands.builder(plugin)
                .install(Adventure.miniMessage())
                .messages(MessageSource.of(Map.of(MessageKeys.NO_PERMISSION.id(), "<red>You need {permission}.</red>")))
                .build();
    }

    @AfterEach
    void tearDown() {
        commands.unregisterAll();
        MockBukkit.unmock();
    }

    @Test
    void thePlayerReceivesTheComponent() {
        commands.register(Command.<CommandSender>named("admin").permission("test.admin").executes(context -> {
        }).build());
        PlayerMock player = server.addPlayer("Alice");

        player.performCommand("admin");

        Component received = player.nextComponentMessage();
        assertEquals("You need test.admin.", PlainTextComponentSerializer.plainText().serialize(received));
        assertEquals(NamedTextColor.RED, received.color());
        assertNull(player.nextComponentMessage());
    }

    @Test
    void thePlatformProvidesTheAudiencesOnPaper() {
        assertTrue(new BukkitPlatform(plugin).capabilities().has(AudienceProvider.class));
    }
}
