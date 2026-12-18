# Commands

A command is an immutable `CommandNode`: a name, aliases, a description, typed parameters, an executor and
subcommands, with who may run it. It is written as a builder, a class or [annotated methods](annotations.md);
the three give the same node, and the same behaviour on every platform.

## The manager

Each platform creates the `CommandManager` of a plugin or a bot:

```java
CommandManager<CommandSender> commands = BukkitCommands.create(plugin);
CommandManager<CommandSource> commands = VelocityCommands.create(plugin, proxy, logger);
CommandManager<JdaSender> commands = JdaCommands.create(jda);
```

`builder(...)` instead of `create(...)` gives the `CommandManagerBuilder`:

| Method | What it gives |
|---|---|
| `install(addon)` | an addon: `Brigadier.addon()`, `Adventure.miniMessage()` |
| `messages(source)` | your texts ([Messages](messages.md)) |
| `failures(handler)` | what each failure sends |
| `renderer(renderer)` | how a message becomes what the sender receives |
| `argumentType(Type.class, type)` | an [argument type](arguments.md) for a class |

The type parameter is the sender of the platform: `CommandSender`, `CommandSource`, `JdaSender`.

## Builder

```java
Parameter<Player> target = Parameter.required("target", Player.class);
Parameter<Integer> amount = Parameter.optional("amount", ArgumentTypes.integer(1, 64), 1);

commands.register(Command.<CommandSender>named("give")
        .aliases("donate")
        .description("Gives diamonds to a player")
        .permission("shop.give")
        .argument(target)
        .argument(amount)
        .executes(context -> context.get(target).getInventory()
                .addItem(new ItemStack(Material.DIAMOND, context.get(amount))))
        .build());
```

`argument("target", Player.class)` and `argument("amount", type)` are shorter forms, when the executor reads
the values by name.

## Classes

A class extends `CommandDefinition`, declares its parameters as fields and runs in `execute`:

```java
final class GiveCommand extends CommandDefinition<CommandSender> {

    private final Parameter<Player> target = required("target", Player.class);
    private final Parameter<Integer> amount = optional("amount", ArgumentTypes.integer(1, 64), 1);

    GiveCommand() {
        super("give");
        description("Gives diamonds to a player");
        permission("shop.give");
        subcommand(new GiveAllCommand());
    }

    @Override
    protected void execute(CommandContext<CommandSender> context) {
        context.get(target).getInventory().addItem(new ItemStack(Material.DIAMOND, context.get(amount)));
    }
}

commands.register(new GiveCommand());
```

The helpers are those of the builder: `required`, `optional`, `greedy`, `parameter(Parameter)`, `suggests`,
`aliases`, `description`, `usage`, `permission`, `requires`, `senderType`, `subcommand`, `async`,
`takeOverLabel` and `metadata`. A class without `execute` is a group: it only holds subcommands.

## Subcommands

A subcommand is a child of its command, with its own name, aliases, parameters and executor:

```java
commands.register(Command.<CommandSender>named("home")
        .subcommand(Command.<CommandSender>named("set").aliases("create").executes(...))
        .subcommand(Command.<CommandSender>named("delete").argument("name", String.class).executes(...))
        .build());
```

- `/home set` runs `set`. The labels ignore case.
- `/home` alone, or `/home unknown`, shows the usage of `home`, since it has no executor.
- The permission, the sender type and the requirements of a command also guard its subcommands: the whole path
  is checked.

## The context

| Method | What it gives |
|---|---|
| `sender()` | the sender |
| `get(parameter)`, `find(parameter)` | the value of a parameter, typed; `find` gives an `Optional` |
| `get("name")`, `find("name")`, `has("name")` | the same, by name |
| `command()` | the node that runs |
| `label()` | the label the sender typed |

An optional parameter left out has its default value, or is absent from `find`.

## Asynchronous commands

`async()` runs the executor on the platform's pool once the checks have passed:

- on Bukkit, on the scheduler's async pool, or Folia's async scheduler;
- on Velocity, on the proxy's scheduler;
- on Discord, on a virtual thread, after deferring the answer, which gives the command fifteen minutes.

An exception in an asynchronous command is reported like in any other: logged, and the sender reads
`command.execution-failed`.

## Registering and unregistering

| Method | What it does |
|---|---|
| `register(command)` | registers a root command with the host; a label used by another command of the manager is refused |
| `replace(command)` | replaces the root command of the same name, or registers it |
| `unregister(name)` | removes a root command from the host, and gives back a label it took |
| `unregisterAll()` | removes every command of the manager, as when the plugin is disabled |
| `commands()` | the registered root commands |

A command that cannot work is refused at `register` with an `InvalidCommandException` that names it: no type
for a parameter, a required parameter after an optional one, a greedy parameter that is not the last, or a limit
of the host.

## Describing the commands

`commands.describe()` gives a `CommandDescription` per root command: name, path, aliases, description, usage,
permission, parameters (name, type, optional, greedy, description) and subcommands. A help command or a web page
reads it; the library does not decide how it looks.

## Metadata

`metadata(key, value)` attaches a value that the core does not read, for a platform or an addon:
`Discord.EPHEMERAL`, `Discord.NSFW`, or your own `MetadataKey`.
