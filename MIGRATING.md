# Migrating from 5.x to 6.0

6.0 rewrites the library around an immutable command model and a single dispatcher, shared by every platform.
The ideas of 5.x carry over: commands, arguments, subcommands, permissions, requirements, completion, and labels
taken over. Nearly every name changes, though, and the 5.x API is gone: a 5.x plugin does not compile against
6.0 without changes. This guide maps one to the other.

## 1. Dependencies

The modules move from the GroupeZ repository to **Maven Central**, under a new group. The Java packages stay
`fr.traqueur.commands`.

| 5.x (`fr.traqueur.commands`, GroupeZ) | 6.0 (`dev.traqueur.commands`, Maven Central) |
|---|---|
| `core` | `core` |
| `platform-spigot` | `platform-bukkit` |
| `platform-paper` | `platform-bukkit` + `addon-brigadier` |
| `platform-velocity` | `platform-velocity` |
| `platform-jda` | `platform-jda` |
| `annotations-addon` | `addon-annotations` |
| `adventure-addon` | `addon-adventure` |
| — | `bom`, `platform-tck` |

Remove the GroupeZ repository and import the `bom` (see the README). The `Updater` is gone: Maven Central and
your dependency tools report the new versions.

## 2. The manager

5.x had one `CommandManager` per platform, built from the plugin. 6.0 has one `CommandManager<S>`, typed by the
sender only, and each platform has an entry point:

```java
// 5.x
CommandManager<MyPlugin> manager = new CommandManager<>(this);
manager.setDebug(true);

// 6.0
CommandManager<CommandSender> commands = BukkitCommands.create(this);
CommandManager<CommandSource> commands = VelocityCommands.create(this, proxy, logger);
CommandManager<JdaSender> commands = JdaCommands.create(jda);
```

| 5.x | 6.0 |
|---|---|
| `registerCommand(command)` | `register(command)` |
| `unregisterCommand(label)` | `unregister(name)` |
| `unregisterAll()` | `unregisterAll()` |
| `registerConverter(Type.class, converter)` | `.argumentType(Type.class, type)` on the builder |
| `setMessageHandler`, `setMessageFormatter` | `.messages(...)`, `.renderer(...)`, `.failures(...)` on the builder |
| `getCommands()` | `commands()`, `describe()` |
| `setDebug(true)` | removed: the failures are logged with their cause |

## 3. Commands

### Inheritance

`Command<T, S>` becomes `CommandDefinition<S>`. A command no longer holds the plugin: pass what it needs to its
constructor. The executor receives a `CommandContext` instead of `(sender, Arguments)`.

```java
// 5.x
public class HealCommand extends Command<MyPlugin, CommandSender> {
    public HealCommand(MyPlugin plugin) {
        super(plugin, "heal");
        setPermission("heal.use");
        setGameOnly(true);
        addArgs("amount", Integer.class);
        addOptionalArgs("target", Player.class);
        addSubCommand(new HealAllCommand(plugin));
    }

    @Override
    public void execute(CommandSender sender, Arguments args) {
        int amount = args.get("amount");
        Optional<Player> target = args.getOptional("target");
    }
}

// 6.0
final class HealCommand extends CommandDefinition<CommandSender> {
    private final Parameter<Integer> amount = required("amount", Integer.class);
    private final Parameter<Player> target = optional("target", Player.class);

    HealCommand() {
        super("heal");
        permission("heal.use");
        senderType(Player.class);
        subcommand(new HealAllCommand());
    }

    @Override
    protected void execute(CommandContext<CommandSender> context) {
        int amount = context.get(amount);
        Optional<Player> target = context.find(target);
    }
}
```

| 5.x `Command` | 6.0 `CommandDefinition` / builder |
|---|---|
| `setPermission(p)` | `permission(p)` |
| `setUsage(u)`, `setDescription(d)` | `usage(u)`, `description(d)` |
| `addAlias(a)` | `aliases(a)` |
| `setGameOnly(true)` | `senderType(Player.class)` |
| `addArgs("name", Type.class)` or `"name:type"` | `required("name", Type.class)` |
| `addOptionalArgs(...)` | `optional("name", Type.class)` or `optional(name, type, default)` |
| infinite argument | `greedy("name")` or `Parameter#asGreedy()` |
| `addArg(name, type, completer)` | `suggests(parameter, provider)` |
| `addSubCommand(...)` | `subcommand(...)` |
| `addRequirements(...)` | `requires(...)` |
| `setOverride(true)` | `takeOverLabel()` |
| `setEnabled(false)` | `unregister(name)`, then `register` again |
| `args.get("name")` | `context.get(parameter)` or `context.get("name")` |
| `args.getOptional("name")` | `context.find(parameter)` or `context.find("name")` |

Subcommands are children of their command: there are no `parent.child` labels any more.

### Builder

```java
// 5.x
manager.command("ping").permission("ping.use").arg("target", Player.class).executor(...).register();

// 6.0
commands.register(Command.<CommandSender>named("ping")
        .permission("ping.use")
        .argument("target", Player.class)
        .executes(context -> ...)
        .build());
```

### Annotations

| 5.x | 6.0 |
|---|---|
| `AnnotationCommandProcessor` | `Annotations.of(commands).register(objects)` |
| `@CommandContainer` + `@Command(name = "a b")` | `@Command("a")` on the class, `@Subcommand("b")` on the method; or `@Command` on methods of a plain class |
| `@Command(permission, description, usage)` | `@Permission`, `@Description`, `@Usage` |
| `@Alias` | `@Alias` |
| `@Command(override = true)` | `@TakeOver` |
| `@Arg("name")` | `@Arg("name")`, also with `description` |
| `@Infinite` | `@Greedy` |
| `@TabComplete(command, arg)` on a method | `@Suggest("method")` on the parameter |
| `@Default`, `Optional<T>` | unchanged |
| — | `@Requires`, `@Async`, `@Range` |

The first parameter is still the sender; its type sets who may run the command. Every method is checked at
`register`: a mistake names the method and the parameter, and nothing is registered.

## 4. Arguments

`ArgumentConverter<T>` (a `Function<String, T>` returning `null` on failure) becomes `ArgumentType<S, T>`:

```java
public final class WarpType implements ArgumentType<CommandSender, Warp> {
    public Class<Warp> valueType() { return Warp.class; }

    public ParseResult<Warp> parse(CommandSender sender, String input) {
        Warp warp = warps.get(input);
        return warp != null ? ParseResult.success(warp) : ParseResult.failure(WARP_UNKNOWN, input);
    }

    public List<Suggestion> suggest(CommandSender sender, String input) {
        return warps.names().stream().map(Suggestion::of).toList();
    }
}
```

A failure carries the message to send. The type also receives the sender, and completes its own values, so a
`TabCompleter` is no longer needed for it. `ArgumentTypes` replaces the built-in converters, with ranges:
`integer(1, 64)`, `decimal(0, 1)`, `choice(...)`, `enumeration(...)`, `duration()`, `uuid()`.

## 5. Requirements

```java
// 5.x
new Requirement<CommandSender>() {
    public boolean check(CommandSender sender) { ... }
    public String errorMessage() { return "§cNot here."; }
};

// 6.0
Requirement.of(sender -> ..., MessageKey.of("myplugin.not-here").message());
```

`errorMessage()` was a text. A requirement now fails with a `Message`, a key with values, which the message
sources translate. The 5.x platform requirements are the platforms' `*Requirements` classes.

## 6. Messages

`MessageHandler` (one getter per message) and `MessageFormatter` become keyed texts:

```java
BukkitCommands.builder(this)
        .messages(MessageSource.of(Map.of(
                MessageKeys.NO_PERMISSION.id(), "&cYou need {permission}.",
                MessageKeys.WRONG_SENDER.id(), "&cOnly a {sender} can do this.")))
        .build();
```

| 5.x `MessageHandler` | 6.0 key |
|---|---|
| `getNoPermissionMessage` | `command.no-permission` (`{permission}`) |
| `getOnlyInGameMessage` | `command.wrong-sender` (`{sender}`) |
| `getRequirementMessage` | the requirement's own message, or `requirement.failed` |
| `getArgNotRecognized`, `getInvalidFormatMessage` | the key of the argument type, as `argument.integer.invalid` |
| usage | `command.usage` (`{usage}`) |
| internal error | `command.execution-failed` |
| `getCommandDisabledMessage` | none: a command is registered or not |

- The source receives the sender's locale, so translating per sender no longer needs a formatter.
- With `addon-adventure`, the texts are MiniMessage, rendered to components. This replaces
  `ComponentMessageFormatter`.
- To change what a failure sends, or to send nothing, use `.failures(FailureHandler)`.

## 7. Platforms

- **Spigot**: package `fr.traqueur.commands.spigot` becomes `fr.traqueur.commands.bukkit`, created with
  `BukkitCommands`.
- **Paper**: `platform-paper` is gone. Use `platform-bukkit` and install `Brigadier.addon()`. Register in
  `onEnable`: Paper builds its command tree once the plugins are enabled.
- **Velocity**: `VelocityCommands`. The platform no longer depends on Adventure; install `addon-adventure` for
  MiniMessage.
- **JDA**:
  - `JdaCommands.create(jda)` or `create(jda, guildId)`; the sender is a `JdaSender` (`GuildSender` or
    `PrivateSender`), which replies with `reply(...)`;
  - the commands are sent to Discord by themselves: there is no `syncCommands()` any more;
  - the 5.x dotted labels become subcommands;
  - the permissions are Discord permission names, or your own `JdaPermissions`.
- **Your own platform**: `CommandPlatform<T, S>` becomes `Platform<S>` (see the README). The platform no longer
  parses or checks anything; extend `PlatformTck` in its tests.
