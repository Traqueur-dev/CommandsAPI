package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.RawCommand;
import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.brigadier.Brigadier;
import fr.traqueur.commands.brigadier.BrigadierBridge;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.suggestion.SuggestionProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** addon-brigadier in {@code STRICT} mode on the proxy, run by the Brigadier of Velocity. */
class VelocityBrigadierTest {

    private final List<Object> runs = new CopyOnWriteArrayList<>();
    private Proxy proxy;
    private CommandManager<CommandSource> commands;

    @BeforeEach
    void setUp() {
        proxy = new Proxy();
        commands = VelocityCommands.builder(proxy.plugin, proxy.server, proxy.logger)
                .messages((key, locale) -> Optional.of(key.id()))
                .install(Brigadier.addon())
                .build();
    }

    @AfterEach
    void tearDown() {
        commands.unregisterAll();
        proxy.pool.shutdownNow();
    }

    @Test
    void eachLabelIsABrigadierCommandWithTypedArguments() {
        commands.register(Command.<CommandSource>named("send").aliases("move")
                .argument("count", ArgumentTypes.integer(1, 5))
                .executes(context -> runs.add(context.get("count"))).build());
        TestSource player = new TestSource.Player(Set.of());

        proxy.execute(player, "send 3");
        proxy.execute(player, "move 4");
        proxy.execute(player, "send 9");

        assertEquals(List.of(3, 4), runs);
        assertInstanceOf(BrigadierCommand.class, proxy.commands.command("move"));
        assertEquals("move", proxy.commands.node("move").getLiteral());
        assertEquals(1, player.messages().size());
        assertTrue(player.messages().getFirst().startsWith("brigadier: Integer must not be more than 5"),
                player.messages().getFirst());
    }

    @Test
    void aCommandIsHiddenFromTheSendersWhoCannotUseIt() {
        commands.register(Command.<CommandSource>named("admin").permission("test.admin")
                .executes(context -> runs.add("admin")).build());

        assertFalse(proxy.commands.node("admin").canUse(new TestSource.Player(Set.of())));
        assertTrue(proxy.commands.node("admin").canUse(new TestSource.Player(Set.of("test.admin"))));
    }

    @Test
    void theSuggestionsComeFromTheLibrary() {
        commands.register(Command.<CommandSource>named("kit")
                .argument("name", String.class)
                .suggests("name", SuggestionProvider.of("starter", "pro"))
                .executes(context -> runs.add(context.get("name"))).build());

        assertEquals(List.of("starter"), proxy.suggest(new TestSource.Player(Set.of()), "kit s"));
    }

    @Test
    void aLabelInUseIsLeftToItsCommandAndUnregisteringFreesTheOthers() {
        com.velocitypowered.api.command.Command foreign = proxy.registerForeign("spawn");
        commands.register(Command.<CommandSource>named("spawn").aliases("hub")
                .executes(context -> runs.add("spawn")).build());

        assertTrue(proxy.commands.runs("spawn", foreign));
        proxy.execute(new TestSource.Console(), "hub");
        assertEquals(List.of("spawn"), runs);

        commands.unregister("spawn");
        assertFalse(proxy.commands.hasCommand("hub"));
        assertTrue(proxy.commands.runs("spawn", foreign));
    }

    @Test
    void thePlatformOffersTheBridge() {
        assertTrue(proxy.platform().capabilities().has(BrigadierBridge.class));
        assertInstanceOf(RawCommand.class, commandOfAPlainManager());
    }

    /** Without the addon, the commands stay raw commands. */
    private Object commandOfAPlainManager() {
        CommandManager<CommandSource> plain = VelocityCommands.create(proxy.plugin, proxy.server, proxy.logger);
        plain.register(Command.<CommandSource>named("plain").executes(context -> runs.add("plain")).build());
        Object command = proxy.commands.command("plain");
        plain.unregisterAll();
        return command;
    }
}
