# Writing a platform

Bukkit, Velocity and Discord are implementations of one interface, `Platform<S>`. Another host, a game server,
a chat bot, a terminal, needs one class and a bridge from the host's commands to the library's dispatcher.

## The platform

A terminal, whose only sender is the person at the keyboard:

```java
public record Console(String name) {
}

public final class TerminalPlatform implements Platform<Console> {

    private final Map<String, Dispatcher<Console>> commands = new ConcurrentHashMap<>();

    @Override
    public String name() {
        return "terminal";
    }

    @Override
    public Class<Console> senderType() {
        return Console.class;
    }

    @Override
    public SenderAccess<Console> senders() {
        return (sender, permission) -> true; // the terminal may do anything
    }

    @Override
    public MessageSink<Console> messages() {
        return (sender, message) -> System.out.println(message.plainText());
    }

    @Override
    public CommandRegistrar<Console> registrar() {
        return (root, dispatcher) -> {
            root.labels().forEach(label -> commands.put(label, dispatcher));
            return () -> root.labels().forEach(commands::remove);
        };
    }

    @Override
    public ExecutionScheduler scheduler() {
        return ExecutionScheduler.of(Executors.newVirtualThreadPerTaskExecutor());
    }

    @Override
    public PlatformLogger logger() {
        return new PlatformLogger() {
            @Override
            public void warn(String message) {
                System.err.println("[warn] " + message);
            }

            @Override
            public void error(String message, Throwable cause) {
                System.err.println("[error] " + message);
                cause.printStackTrace();
            }
        };
    }

    /** What the host calls when a line is typed. */
    public void run(Console sender, String line) {
        List<String> words = List.of(line.trim().split("\\s+"));
        Dispatcher<Console> dispatcher = commands.get(words.getFirst());
        if (dispatcher == null) {
            System.out.println("Unknown command.");
            return;
        }
        dispatcher.dispatch(sender, CommandInput.tokens(words.getFirst(), words.subList(1, words.size())));
    }
}
```

```java
TerminalPlatform terminal = new TerminalPlatform();
CommandManager<Console> commands = CommandManager.builder(terminal).build();
commands.register(Command.<Console>named("hello")
        .argument("name", String.class)
        .executes(context -> System.out.println("Hello, " + context.get("name")))
        .build());

terminal.run(new Console("me"), "hello world");
```

## What each part does

| Part | Gives |
|---|---|
| `senders()` | the permissions, the sender's language (`Locale.ROOT` by default) and the name of a sender type in `command.wrong-sender` |
| `messages()` | how a rendered message reaches a sender |
| `registrar()` | how a root command reaches the host, and how it leaves; `refresh()` when the host must resend its tree |
| `scheduler()` | where the `async()` commands run |
| `logger()` | where the warnings and the errors of the commands go |
| `contribute(types)` | the argument types of the host, such as its players |
| `texts()` | the English texts of the platform's message keys |
| `capabilities()` | what the addons can ask, such as a `BrigadierBridge` or an `AudienceProvider` |

The last three have defaults.

## The dispatcher

The registrar receives a `Dispatcher` with each root command. It does everything the platform does not:

- `dispatch(sender, input)` routes, checks the sender, parses, runs, and sends the failure message itself; the
  result only says what happened. A line of words is `CommandInput.tokens(label, arguments)`; values the host
  already parsed, as Discord's options, are `CommandInput.named(path, values)`.
- `suggest(sender, tokens)` completes the last word of a line.
- `isVisible(sender, path)` tells whether to show a command to a sender.

It is safe to call from any thread.

## Labels

When a label is in use on the host and the command's `labelPolicy()` is `TAKE_OVER`, the registrar takes it,
and gives it back when the registration is undone, if the host allows it. Otherwise the label stays with its
holder, and the registrar logs a warning.

## Testing it: the platform suite

`platform-tck` holds the scenarios every platform passes: arguments, aliases, subcommands, permissions, sender
types, requirements, suggestions, labels in use, unregistering. Extend `PlatformTck` and give it a
`TckHarness`, which drives your host:

```kotlin
dependencies {
    testImplementation("dev.traqueur.commands:platform-tck")
}
```

```java
class TerminalPlatformTckTest extends PlatformTck<Console> {

    @Override
    protected TckHarness<Console> createHarness() {
        return new TerminalHarness(); // creates senders, runs lines, reads what they received
    }
}
```

A host without some feature says so in the harness, and the scenarios that need it are skipped:
`restoresTakenLabels()`, `hasForeignCommands()`, `completesSubcommands()`. The harnesses of the
[Bukkit](../platforms/bukkit/src/test), [Velocity](../platforms/velocity/src/test) and
[Discord](../platforms/jda/src/test) platforms are worked examples.
