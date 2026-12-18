package fr.traqueur.commands.adventure;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.adventure.internal.MiniMessageRenderer;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.message.MessageSource;
import fr.traqueur.commands.message.RenderedMessage;
import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The messages rendered in MiniMessage, sent to the audiences, or as text where the platform has none. */
class AdventureTest {

    private static final MessageSource TEXTS = MessageSource.of(Map.of(
            MessageKeys.NO_PERMISSION.id(), "<red>You need <b>{permission}</b>.</red>",
            MessageKeys.ARGUMENT_INTEGER_INVALID.id(), "<red>'{input}' is not a number.</red>"));

    /** A sender that is its own audience, and keeps the components and the texts it receives. */
    static final class Sender implements Audience {
        final List<Component> components = new CopyOnWriteArrayList<>();
        final List<String> texts = new CopyOnWriteArrayList<>();

        @Override
        public void sendMessage(Component message) {
            components.add(message);
        }
    }

    /** A platform that may or may not provide the audiences. */
    static final class Server implements Platform<Sender> {
        final boolean audiences;
        final List<String> warnings = new CopyOnWriteArrayList<>();

        Server(boolean audiences) {
            this.audiences = audiences;
        }

        @Override
        public String name() {
            return "test";
        }

        @Override
        public Class<Sender> senderType() {
            return Sender.class;
        }

        @Override
        public SenderAccess<Sender> senders() {
            return (sender, permission) -> false;
        }

        @Override
        public MessageSink<Sender> messages() {
            return (sender, message) -> sender.texts.add(message.plainText());
        }

        @Override
        public CommandRegistrar<Sender> registrar() {
            return (root, dispatcher) -> () -> {
            };
        }

        @Override
        public ExecutionScheduler scheduler() {
            return ExecutionScheduler.callerThread();
        }

        @Override
        public PlatformLogger logger() {
            return new PlatformLogger() {
                @Override
                public void warn(String message) {
                    warnings.add(message);
                }

                @Override
                public void error(String message, Throwable cause) {
                }
            };
        }

        @Override
        public Capabilities capabilities() {
            return audiences ? Capabilities.builder()
                    .provide(AudienceProvider.class, () -> (AudienceProvider<Sender>) sender -> sender).build()
                    : Capabilities.none();
        }
    }

    private static CommandManager<Sender> manager(Server server, Adventure addon) {
        CommandManager<Sender> commands = CommandManager.builder(server).install(addon).messages(TEXTS).build();
        commands.register(Command.<Sender>named("admin").permission("test.admin").executes(context -> {
        }).build());
        commands.register(Command.<Sender>named("give").argument("amount", Integer.class).executes(context -> {
        }).build());
        return commands;
    }

    private static void run(CommandManager<Sender> commands, Sender sender, String label, String... arguments) {
        commands.dispatcher().dispatch(sender, CommandInput.tokens(label, List.of(arguments)));
    }

    @Test
    void theAudienceReceivesTheStyledComponent() {
        Server server = new Server(true);
        CommandManager<Sender> commands = manager(server, Adventure.miniMessage());
        Sender sender = new Sender();

        run(commands, sender, "admin");

        assertEquals(List.of(), sender.texts);
        Component received = sender.components.getFirst();
        assertEquals(NamedTextColor.RED, received.color());
        assertTrue(hasBold(received));
        assertEquals(List.of(), server.warnings);
    }

    @Test
    void theValuesAreTextNotTags() {
        CommandManager<Sender> commands = manager(new Server(true), Adventure.miniMessage());
        Sender sender = new Sender();

        run(commands, sender, "give", "<bold>lots");

        Component received = sender.components.getFirst();
        assertFalse(hasBold(received));
        assertEquals("'<bold>lots' is not a number.",
                net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(received));
    }

    @Test
    void withoutAudiencesTheSenderReadsThePlainTextAndAWarningIsLogged() {
        Server server = new Server(false);
        CommandManager<Sender> commands = manager(server, Adventure.miniMessage());
        Sender sender = new Sender();

        run(commands, sender, "admin");

        assertEquals(List.of(), sender.components);
        assertEquals(List.of("You need test.admin."), sender.texts);
        assertEquals(1, server.warnings.size());
        assertTrue(server.warnings.getFirst().contains("AudienceProvider"), server.warnings.getFirst());
    }

    @Test
    void thePluginMayGiveItsOwnParser() {
        MiniMessage withPrefix = MiniMessage.builder()
                .editTags(tags -> tags.resolver(TagResolver.resolver(Placeholder.parsed("prefix", "<gray>[Shop]</gray> "))))
                .build();
        CommandManager<Sender> commands = CommandManager.builder(new Server(true))
                .install(Adventure.miniMessage(withPrefix))
                .messages(MessageSource.of(Map.of(MessageKeys.NO_PERMISSION.id(), "<prefix>No.")))
                .build();
        commands.register(Command.<Sender>named("admin").permission("test.admin").executes(context -> {
        }).build());
        Sender sender = new Sender();

        run(commands, sender, "admin");

        assertEquals("[Shop] No.", net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(sender.components.getFirst()));
    }

    @Test
    void theRendererGivesAComponentMessageWithItsPlainText() {
        RenderedMessage message = new MiniMessageRenderer<Sender>(MiniMessage.miniMessage())
                .render(null, "<green>Hello {name}</green>", Map.of("name", "<red>Bob"));

        ComponentMessage component = assertInstanceOf(ComponentMessage.class, message);
        assertEquals("Hello <red>Bob", component.plainText());
        assertEquals(NamedTextColor.GREEN, component.component().color());
    }

    private static boolean hasBold(Component component) {
        return component.decoration(TextDecoration.BOLD) == TextDecoration.State.TRUE
                || component.children().stream().anyMatch(AdventureTest::hasBold);
    }
}
