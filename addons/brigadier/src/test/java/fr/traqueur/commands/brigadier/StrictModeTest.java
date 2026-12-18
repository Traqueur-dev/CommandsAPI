package fr.traqueur.commands.brigadier;

import com.mojang.brigadier.arguments.StringArgumentType;
import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.message.MessageKey;
import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.suggestion.SuggestionProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The commands of {@link MessageMode#STRICT} on a real Brigadier dispatcher. */
class StrictModeTest {

    private static final MessageKey DENIED = MessageKey.of("test.denied");

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final BrigadierHost host = new BrigadierHost();
    private final List<Object> runs = new CopyOnWriteArrayList<>();
    private CommandManager<Sender> commands;

    @BeforeEach
    void setUp() {
        commands = manager(MessageMode.STRICT);
    }

    @AfterEach
    void tearDown() {
        commands.unregisterAll();
        pool.shutdownNow();
    }

    private CommandManager<Sender> manager(MessageMode mode) {
        return CommandManager.builder(new HostPlatform(host, pool))
                .messages((key, locale) -> Optional.of(key.id()))
                .install(Brigadier.addon(mode))
                .build();
    }

    @Test
    void brigadierRefusesANumberOutOfItsBounds() {
        commands.register(Command.<Sender>named("give").argument("amount", ArgumentTypes.integer(1, 64))
                .executes(context -> runs.add(context.get("amount"))).build());
        Sender player = new Sender.Player();

        host.execute(player, "give 99");
        host.execute(player, "give 5");

        assertEquals(List.of(5), runs);
        assertEquals(1, player.received().size());
        assertTrue(player.received().getFirst().startsWith("brigadier: Integer must not be more than 64"),
                player.received().getFirst());
    }

    @Test
    void aBooleanIsTypedAndADecimalKeepsItsBounds() {
        commands.register(Command.<Sender>named("toggle").argument("on", Boolean.class)
                .executes(context -> runs.add(context.get("on"))).build());
        commands.register(Command.<Sender>named("speed").argument("value", ArgumentTypes.decimal(0, 1))
                .executes(context -> runs.add(context.get("value"))).build());
        Sender player = new Sender.Player();

        host.execute(player, "toggle maybe");
        host.execute(player, "toggle true");
        host.execute(player, "speed 2");
        host.execute(player, "speed 0.5");

        assertEquals(List.of(true, 0.5), runs);
        assertEquals(2, player.received().size());
    }

    @Test
    void aCommandTheSenderCannotUseIsUnknownAndNotSuggested() {
        commands.register(Command.<Sender>named("admin").permission("test.admin")
                .executes(context -> runs.add("admin")).build());
        commands.register(Command.<Sender>named("heal").senderType(Sender.Player.class)
                .executes(context -> runs.add("heal")).build());
        Sender guest = new Sender.Player();
        Sender op = new Sender.Player("test.admin");
        Sender console = new Sender.Console();

        host.execute(guest, "admin");
        host.execute(console, "heal");
        host.execute(op, "admin");

        assertEquals(List.of("admin"), runs);
        assertEquals(List.of("brigadier: Unknown command"), guest.received());
        assertEquals(List.of("brigadier: Unknown command"), console.received());
        // A server sends each client the nodes the client can use: the requirement of the node decides it.
        assertFalse(host.node("admin").canUse(new Source(guest)));
        assertTrue(host.node("admin").canUse(new Source(op)));
        assertFalse(host.node("heal").canUse(new Source(console)));
    }

    @Test
    void optionalParametersTakeTheirDefaultAndAGreedyOneTakesTheRest() {
        commands.register(Command.<Sender>named("tp")
                .argument(Parameter.required("x", Integer.class))
                .argument(Parameter.optional("y", Integer.class, 7))
                .executes(context -> runs.add(context.<Integer>get("x") + "," + context.<Integer>get("y"))).build());
        commands.register(Command.<Sender>named("say")
                .argument(Parameter.required("message", String.class).asGreedy())
                .executes(context -> runs.add(context.get("message"))).build());
        Sender player = new Sender.Player();

        host.execute(player, "tp 3");
        host.execute(player, "tp 3 4");
        host.execute(player, "say hello brave world");
        host.execute(player, "tp");

        assertEquals(List.of("3,7", "3,4", "hello brave world"), runs);
        assertEquals(1, player.received().size());
    }

    @Test
    void subcommandsAnswerToTheirAliasesAndSuggestTheirValues() {
        commands.register(Command.<Sender>named("kit").aliases("kits")
                .subcommand(Command.<Sender>named("give").aliases("get")
                        .argument("name", String.class)
                        .suggests("name", SuggestionProvider.of("starter", "pro"))
                        .executes(context -> runs.add(context.get("name"))))
                .build());
        Sender player = new Sender.Player();

        host.execute(player, "kit get starter");
        host.execute(player, "kits give pro");

        assertEquals(List.of("starter", "pro"), runs);
        assertEquals(List.of("starter"), host.suggest(player, "kit give s"));
        assertEquals(List.of("get", "give"), host.suggest(player, "kit g"));
    }

    @Test
    void aNativeArgumentHandsItsResolvedValueToTheCommand() {
        ArgumentType<Sender, Sender> target = new ArgumentType<>() {
            @Override
            public Class<Sender> valueType() {
                return Sender.class;
            }

            @Override
            public ParseResult<Sender> parse(Sender sender, String input) {
                throw new AssertionError("The library must not parse a native argument");
            }
        };
        Sender resolved = new Sender.Player();
        host.nativeType(target, new NativeArgument<>(StringArgumentType.word(), (context, name) -> resolved));
        commands.register(Command.<Sender>named("pick").argument("target", target)
                .executes(context -> runs.add(context.get("target"))).build());

        host.execute(new Sender.Player(), "pick me");

        assertEquals(1, runs.size());
        assertSame(resolved, runs.getFirst());
    }

    @Test
    void aRequirementIsAnsweredWithTheMessageOfTheLibrary() {
        commands.register(Command.<Sender>named("fly")
                .requires(Requirement.of(sender -> false, DENIED.message()))
                .executes(context -> runs.add("fly")).build());
        Sender player = new Sender.Player();

        host.execute(player, "fly");

        assertEquals(List.of(), runs);
        assertEquals(List.of(DENIED.id()), player.received());
    }

    @Test
    void unregisteringRemovesTheNodes() {
        commands.register(Command.<Sender>named("spawn").aliases("hub").executes(context -> runs.add("spawn")).build());
        assertTrue(host.has("spawn"));
        assertTrue(host.has("hub"));

        commands.unregister("spawn");

        assertFalse(host.has("spawn"));
        assertFalse(host.has("hub"));
    }

    @Test
    void aNodeTheHostKeepsHidesOnceItsCommandIsUnregisteredInBothModes() {
        host.keepsNodes = true;
        CommandManager<Sender> library = manager(MessageMode.LIBRARY);
        commands.register(Command.<Sender>named("spawn").executes(context -> runs.add("spawn")).build());
        library.register(Command.<Sender>named("warp").executes(context -> runs.add("warp")).build());
        Sender player = new Sender.Player();

        commands.unregister("spawn");
        library.unregister("warp");
        host.execute(player, "spawn");
        host.execute(player, "warp");

        assertEquals(List.of(), runs);
        assertEquals(List.of("brigadier: Unknown command", "brigadier: Unknown command"), player.received());

        commands.register(Command.<Sender>named("spawn").executes(context -> runs.add("spawn again")).build());
        host.execute(player, "spawn");
        assertEquals(List.of("spawn again"), runs);
        host.keepsNodes = false;
        library.unregisterAll();
    }

    @Test
    void installingWithoutTheCapabilityNamesThePlatform() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> CommandManager.builder(new HostPlatform(host, pool, false))
                        .install(Brigadier.addon())
                        .build());

        assertTrue(error.getMessage().contains("brigadier-host"), error.getMessage());
    }

    @Test
    void bothModesRunACommandBehindExecuteRun() {
        host.registerExecute();
        commands.register(Command.<Sender>named("heal").argument("amount", Integer.class)
                .executes(context -> runs.add("strict " + context.get("amount"))).build());
        CommandManager<Sender> library = manager(MessageMode.LIBRARY);
        library.register(Command.<Sender>named("feed").argument("amount", Integer.class)
                .executes(context -> runs.add("library " + context.get("amount"))).build());
        Sender player = new Sender.Player();

        host.execute(player, "execute run heal 3");
        host.execute(player, "execute run feed 4");
        library.unregisterAll();

        assertEquals(List.of("strict 3", "library 4"), runs);
        assertEquals(List.of(), player.received());
    }
}
