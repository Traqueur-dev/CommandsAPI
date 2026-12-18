package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.CommandSource;
import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.adventure.Adventure;
import fr.traqueur.commands.adventure.AudienceProvider;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.message.MessageSource;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** addon-adventure on the proxy: MiniMessage texts reach the command sources as styled components. */
class VelocityAdventureTest {

    private final Proxy proxy = new Proxy();
    private final CommandManager<CommandSource> commands = VelocityCommands.builder(proxy.plugin, proxy.server, proxy.logger)
            .install(Adventure.miniMessage())
            .messages(MessageSource.of(Map.of(
                    MessageKeys.NO_PERMISSION.id(), "<red>You need <b>{permission}</b>.</red>",
                    MessageKeys.ARGUMENT_INTEGER_INVALID.id(), "<red>'{input}' is not a number.</red>")))
            .build();

    @AfterEach
    void tearDown() {
        commands.unregisterAll();
        proxy.pool.shutdownNow();
    }

    @Test
    void theSourceReceivesAStyledComponent() {
        commands.register(Command.<CommandSource>named("admin").permission("test.admin").executes(context -> {
        }).build());
        TestSource player = new TestSource.Player(Set.of());

        proxy.execute(player, "admin");

        Component received = player.components().getFirst();
        assertEquals(List.of("You need test.admin."), player.messages());
        assertEquals(NamedTextColor.RED, received.color());
    }

    @Test
    void whatTheSenderTypedIsTextNotTags() {
        commands.register(Command.<CommandSource>named("give").argument("amount", Integer.class).executes(context -> {
        }).build());
        TestSource player = new TestSource.Player(Set.of());

        proxy.execute(player, "give <bold>lots");

        assertEquals(List.of("'<bold>lots' is not a number."), player.messages());
        assertFalse(hasBold(player.components().getFirst()));
    }

    @Test
    void thePlatformProvidesTheAudiences() {
        assertTrue(proxy.platform().capabilities().has(AudienceProvider.class));
    }

    private static boolean hasBold(Component component) {
        return component.decoration(TextDecoration.BOLD) == TextDecoration.State.TRUE
                || component.children().stream().anyMatch(VelocityAdventureTest::hasBold);
    }
}
