package fr.traqueur.commands;

import fr.traqueur.commands.TestPlatform.Sender;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.CommandBuilder;
import fr.traqueur.commands.command.InvalidCommandException;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.failure.CommandFailure;
import fr.traqueur.commands.failure.FailureHandler;
import fr.traqueur.commands.message.MessageKey;
import fr.traqueur.commands.message.MessageRenderer;
import fr.traqueur.commands.message.MessageSource;
import fr.traqueur.commands.message.RenderedMessage;
import fr.traqueur.commands.spi.Addon;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.spi.InstallContext;
import fr.traqueur.commands.suggestion.Suggestion;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandManagerTest {

    record Point(int x, int y) {
    }

    private final TestPlatform platform = new TestPlatform();
    private final List<String> runs = new ArrayList<>();

    private CommandBuilder<Sender> command(String name) {
        return Command.<Sender>named(name).executes(context -> runs.add(name));
    }

    private Dispatcher.Result run(CommandManager<Sender> commands, Sender sender, String line) {
        List<String> words = List.of(line.split(" "));
        return commands.dispatcher().dispatch(sender, CommandInput.tokens(words.getFirst(), words.subList(1, words.size())));
    }

    @Test
    void registersWithTheHostAndRefreshesIt() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        commands.register(command("ping").build());
        commands.register(command("pong").build());

        assertEquals(List.of("ping", "pong"), platform.registered);
        assertEquals(2, platform.refreshes);
        assertEquals(List.of("ping", "pong"), commands.commands().stream().map(c -> c.name()).toList());
        assertEquals("/ping", commands.describe().getFirst().usage());

        assertTrue(commands.unregister("PING"));
        assertFalse(commands.unregister("ping"));
        assertEquals(List.of("pong"), platform.registered);
        commands.unregisterAll();
        assertEquals(List.of(), platform.registered);
    }

    @Test
    void aLabelBelongsToOneRootCommand() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        commands.register(command("teleport").aliases("tp").build());

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> commands.register(command("tp").build()));
        assertTrue(error.getMessage().contains("'tp'"), error.getMessage());
        assertEquals(List.of("teleport"), platform.registered);
    }

    @Test
    void aParameterWithoutArgumentTypeIsRefusedAtRegistration() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        InvalidCommandException error = assertThrows(InvalidCommandException.class,
                () -> commands.register(Command.<Sender>named("tp").subcommand(command("to").argument("where", Point.class)).build()));
        assertTrue(error.getMessage().startsWith("Command 'tp to': no argument type is known for the parameter 'where'"),
                error.getMessage());
        assertTrue(platform.registered.isEmpty());

        commands.argumentTypes().register(Point.class, point());
        commands.register(Command.<Sender>named("tp").subcommand(command("to").argument("where", Point.class)).build());
        assertEquals(List.of("tp"), platform.registered);
    }

    @Test
    void replaceKeepsThePreviousCommandWhenTheNewOneCannotBeBound() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        commands.register(command("motd").build());
        assertThrows(InvalidCommandException.class,
                () -> commands.replace(command("motd").argument("where", Point.class).build()));
        assertEquals(List.of("motd"), platform.registered);
        assertTrue(run(commands, new Sender("a"), "motd").isSuccess());
    }

    @Test
    void namedInputsTakeResolvedValuesAndParseTexts() {
        CommandManager<Sender> commands = CommandManager.builder(platform).argumentType(Point.class, point()).build();
        List<Object> received = new ArrayList<>();
        commands.register(Command.<Sender>named("tp").subcommand(Command.<Sender>named("to")
                .argument("where", Point.class)
                .argument(Parameter.optional("speed", int.class, 1))
                .executes(context -> {
                    received.add(context.get("where"));
                    received.add(context.get("speed"));
                })).build());

        Dispatcher.Result result = commands.dispatcher().dispatch(new Sender("a"),
                CommandInput.named(List.of("tp", "to"), Map.of("where", new Point(1, 2), "speed", "3")));

        assertTrue(result.isSuccess());
        assertEquals(List.of(new Point(1, 2), 3), received);
    }

    @Test
    void aNamedValueWithoutItsParameterShowsTheUsage() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        List<String> runs = new ArrayList<>();
        commands.register(command("give").argument("amount", int.class).executes(context -> runs.add("give")).build());

        Dispatcher.Result result = commands.dispatcher().dispatch(new Sender("a"),
                CommandInput.named(List.of("give"), Map.of("amount", "2", "target", "bob")));

        assertInstanceOf(CommandFailure.Usage.class, assertInstanceOf(Dispatcher.Result.Rejected.class, result).failure());
        assertEquals(List.of(), runs);
    }

    @Test
    void aNamedValueOfTheWrongTypeIsAnError() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        commands.register(command("give").argument("amount", int.class).build());

        Dispatcher.Result result = commands.dispatcher().dispatch(new Sender("a"),
                CommandInput.named(List.of("give"), Map.of("amount", 2.5)));

        CommandFailure failure = assertInstanceOf(Dispatcher.Result.Rejected.class, result).failure();
        assertInstanceOf(IllegalArgumentException.class, assertInstanceOf(CommandFailure.ExecutionFailed.class, failure).cause());
        assertEquals(1, platform.errors.size());
    }

    @Test
    void anUnknownLabelIsReported() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        Sender sender = new Sender("a");
        Dispatcher.Result result = run(commands, sender, "nothing here");
        assertEquals(new CommandFailure.UnknownCommand("nothing"), assertInstanceOf(Dispatcher.Result.Rejected.class, result).failure());
        assertEquals(List.of("Unknown command: nothing."), sender.received());
    }

    @Test
    void theContextReadsValuesAndDefaults() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        Parameter<String> reason = Parameter.optional("reason", String.class);
        Parameter<Integer> days = Parameter.optional("days", int.class, 7);
        List<Object> seen = new ArrayList<>();
        commands.register(Command.<Sender>named("ban").argument(days).argument(reason).executes(context -> {
            seen.add(context.get(days));
            seen.add(context.find(reason));
            seen.add(context.has("days"));
            seen.add(context.label());
            seen.add(assertThrows(NoSuchElementException.class, () -> context.get(reason)).getMessage());
            seen.add(assertThrows(IllegalArgumentException.class, () -> context.get("nothing")).getMessage());
        }).aliases("b").build());

        assertTrue(run(commands, new Sender("a"), "b").isSuccess());

        assertEquals(List.of(7, Optional.empty(), false, "b",
                "The parameter 'reason' was left out and has no default value: read it with find",
                "The command 'ban' has no parameter named 'nothing'"), seen);
    }

    @Test
    void anArgumentTypeThatThrowsGivesAnInvalidArgument() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        ArgumentType<Sender, Point> broken = new ArgumentType<>() {
            @Override
            public Class<Point> valueType() {
                return Point.class;
            }

            @Override
            public ParseResult<Point> parse(Sender sender, String input) {
                throw new IllegalStateException("broken");
            }
        };
        commands.register(command("tp").argument("where", broken).build());
        Sender sender = new Sender("a");

        Dispatcher.Result result = run(commands, sender, "tp here");

        assertInstanceOf(CommandFailure.InvalidArgument.class, assertInstanceOf(Dispatcher.Result.Rejected.class, result).failure());
        assertEquals(List.of("'here' is not a valid argument."), sender.received());
        assertEquals(1, platform.errors.size());
    }

    @Test
    void anExceptionIsLoggedWithItsCause() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        IllegalStateException cause = new IllegalStateException("expected");
        commands.register(Command.<Sender>named("crash").executes(context -> {
            throw new java.lang.reflect.InvocationTargetException(cause);
        }).build());
        Sender sender = new Sender("a");

        run(commands, sender, "crash");

        assertEquals(List.of(cause), platform.errors);
        assertEquals(List.of("An error occurred while running this command."), sender.received());
    }

    @Test
    void visibilityAndSuggestionsFollowPermissions() {
        CommandManager<Sender> commands = CommandManager.builder(platform).build();
        commands.register(Command.<Sender>named("shop")
                .subcommand(command("buy").argument("item", String.class)
                        .suggests("item", (sender, input) -> List.of(Suggestion.of("apple", "Red"), Suggestion.of("bread"))))
                .subcommand(command("admin").permission("shop.admin"))
                .build());
        Sender guest = new Sender("guest");

        assertTrue(commands.dispatcher().isVisible(guest, List.of("shop", "buy")));
        assertFalse(commands.dispatcher().isVisible(guest, List.of("shop", "admin")));
        assertFalse(commands.dispatcher().isVisible(guest, List.of("shop", "unknown")));
        assertEquals(List.of(Suggestion.of("apple", "Red")),
                commands.dispatcher().suggest(guest, List.of("shop", "buy"), "item", "A"));
        assertEquals(List.of(), commands.dispatcher().suggest(guest, List.of("shop", "admin"), "item", ""));
        assertEquals(List.of(), commands.dispatcher().suggest(guest, new CommandInput.Tokens("shop", List.of())));
    }

    @Test
    void thePluginTextsComeFirstThenTheAddonsThenTheCore() {
        MessageKey addonKey = MessageKey.of("addon.hello");
        Addon addon = new Addon() {
            @Override
            public String id() {
                return "greeter";
            }

            @Override
            public <S> void install(InstallContext<S> context) {
                context.messages(MessageSource.of(Map.of("addon.hello", "Hello from the addon",
                        "command.usage", "Addon usage")));
            }
        };
        CommandManager<Sender> commands = CommandManager.builder(platform)
                .install(addon)
                .messages(MessageSource.of(Map.of("command.usage", "Plugin usage: {usage}")))
                .failures(FailureHandler.<Sender>defaults()
                        .on(CommandFailure.NoPermission.class, (sender, failure) -> Optional.of(addonKey.message())))
                .build();
        commands.register(command("give").argument("x", int.class).build());
        commands.register(command("ban").permission("ban").build());
        Sender sender = new Sender("a");

        run(commands, sender, "give");
        run(commands, sender, "give x");
        run(commands, sender, "ban");

        assertEquals(List.of("Plugin usage: /give <x>", "'x' is not a whole number.", "Hello from the addon"),
                sender.received());
    }

    @Test
    void thePlatformTextsComeAfterTheAddonsAndBeforeTheCore() {
        platform.texts = MessageSource.of(Map.of("command.usage", "Platform usage",
                "argument.integer.invalid", "Platform: '{input}' is not a number"));
        Addon addon = new Addon() {
            @Override
            public String id() {
                return "usage";
            }

            @Override
            public <S> void install(InstallContext<S> context) {
                context.messages(MessageSource.of(Map.of("command.usage", "Addon usage")));
            }
        };
        CommandManager<Sender> commands = CommandManager.builder(platform).install(addon).build();
        commands.register(command("give").argument("x", int.class).build());
        Sender sender = new Sender("a");

        run(commands, sender, "give");
        run(commands, sender, "give x");
        run(commands, sender, "nothing");

        assertEquals(List.of("Addon usage", "Platform: 'x' is not a number", "Unknown command: nothing."),
                sender.received());
    }

    @Test
    void aMissingTextFallsBackToTheKeyAndIsReportedOnce() {
        MessageKey unknown = MessageKey.of("nowhere.to-be-found");
        CommandManager<Sender> commands = CommandManager.builder(platform)
                .failures((sender, failure) -> Optional.of(unknown.message()))
                .build();
        Sender sender = new Sender("a");

        run(commands, sender, "a");
        run(commands, sender, "b");

        assertEquals(List.of("nowhere.to-be-found", "nowhere.to-be-found"), sender.received());
        assertEquals(1, platform.warnings.size());
    }

    @Test
    void addonsReplaceTheRegistrarAndTheRenderer() {
        List<String> wrapped = new CopyOnWriteArrayList<>();
        Addon addon = new Addon() {
            @Override
            public String id() {
                return "wrapper";
            }

            @Override
            public <S> void install(InstallContext<S> context) {
                context.registrar(previous -> (root, dispatcher) -> {
                    wrapped.add(root.name());
                    return previous.register(root, dispatcher);
                });
                context.renderer((sender, template, values) -> RenderedMessage.text("[x] " + MessageRenderer.fill(template, values)));
            }
        };
        CommandManager<Sender> commands = CommandManager.builder(platform).install(addon).build();
        commands.register(command("ping").permission("ping").build());
        Sender sender = new Sender("a");

        run(commands, sender, "ping");

        assertEquals(List.of("ping"), wrapped);
        assertEquals(List.of("ping"), platform.registered);
        assertEquals(List.of("[x] You do not have the permission to use this command."), sender.received());
    }

    @Test
    void anAddonWrapsTheSinkOfThePlatform() {
        List<String> intercepted = new CopyOnWriteArrayList<>();
        Addon addon = new Addon() {
            @Override
            public String id() {
                return "sink";
            }

            @Override
            public <S> void install(InstallContext<S> context) {
                context.sink(previous -> (sender, message) -> {
                    intercepted.add(message.plainText());
                    previous.send(sender, RenderedMessage.text("<" + message.plainText() + ">"));
                });
            }
        };
        CommandManager<Sender> commands = CommandManager.builder(platform).install(addon).build();
        commands.register(command("ping").permission("ping").build());
        Sender sender = new Sender("a");

        run(commands, sender, "ping");

        assertEquals(List.of("You do not have the permission to use this command."), intercepted);
        assertEquals(List.of("<You do not have the permission to use this command.>"), sender.received());
    }

    @Test
    void anAddonIsInstalledOnce() {
        Addon addon = new Addon() {
            @Override
            public String id() {
                return "twice";
            }

            @Override
            public <S> void install(InstallContext<S> context) {
            }
        };
        assertThrows(IllegalStateException.class, () -> CommandManager.builder(platform).install(addon).install(addon).build());
    }

    @Test
    void theLocaleOfTheSenderChoosesTheText() {
        MessageSource french = (key, locale) -> locale.equals(Locale.FRENCH) && key.id().equals("command.no-permission")
                ? Optional.of("Permission refusée.") : Optional.empty();
        CommandManager<Sender> commands = CommandManager.builder(platform).messages(french).build();
        commands.register(command("ban").permission("ban").build());
        Sender french1 = new Sender("a", Set.of(), Locale.FRENCH, new CopyOnWriteArrayList<>());
        Sender english = new Sender("b");

        run(commands, french1, "ban");
        run(commands, english, "ban");

        assertEquals(List.of("Permission refusée."), french1.received());
        assertEquals(List.of("You do not have the permission to use this command."), english.received());
    }

    private static ArgumentType<Sender, Point> point() {
        return new ArgumentType<>() {
            @Override
            public Class<Point> valueType() {
                return Point.class;
            }

            @Override
            public ParseResult<Point> parse(Sender sender, String input) {
                String[] parts = input.split(",");
                return ParseResult.success(new Point(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])));
            }
        };
    }
}
