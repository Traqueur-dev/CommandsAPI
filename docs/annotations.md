# Annotations

`addon-annotations` writes commands as annotated methods. They become the same commands as with the builder.

```kotlin
implementation("dev.traqueur.commands:addon-annotations")
```

## A class is a command

```java
@Command("warp")
@Description("Lists the warps")
@Alias("warps")
final class WarpCommand {

    private final Map<String, Location> warps = new ConcurrentHashMap<>();

    @Execute
    void list(CommandSender sender) {
        sender.sendMessage("Warps: " + String.join(", ", warps.keySet()));
    }

    @Subcommand("go")
    void go(Player sender, @Suggest("names") String name) {
        sender.teleport(warps.get(name));
    }

    @Subcommand("set")
    @Permission("warp.set")
    void set(Player sender, String name, @Range(min = 0, max = 10) @Default("0") int cost) {
        warps.put(name, sender.getLocation());
    }

    @Subcommand("admin clear")
    @Permission("warp.admin")
    void clear(CommandSender sender) {
        warps.clear();
    }

    List<String> names(CommandSender sender, String input) {
        return List.copyOf(warps.keySet());
    }
}

Annotations.of(commands).register(new WarpCommand());
```

- `@Execute` runs the command itself; a class without it is a group of subcommands.
- `@Subcommand("admin clear")` adds a subcommand by its path below the command. A path no method runs, here
  `admin`, is a group.
- In a class **without** `@Command`, each method annotated with `@Command("name")` is a root command of its own.

## Parameters

- **The sender**: the first parameter is always the sender. Its type, the platform's sender or a subtype such as
  `Player` or `GuildSender`, sets who may run the command.
- **The arguments**: the other parameters, in order. Their names are the Java names, kept by the `-parameters`
  flag of the compiler, or `@Arg("name")`.
- **Not arguments**: a `CommandContext`, and the types an injector gives, may come anywhere after the sender.

```kotlin
tasks.withType<JavaCompile>().configureEach { options.compilerArgs.add("-parameters") }
```

| On an argument | Meaning |
|---|---|
| `@Arg("name")`, `@Arg(description = "...")` | its name and its description |
| `@Default("1")` | optional, with this value when left out; the text goes through the type at registration |
| `Optional<T>` | optional, empty when left out |
| `@Greedy` | takes the rest of the line |
| `@Range(min = 1, max = 64)` | bounds an `int`, `long` or `double` |
| `@Suggest("method")` | completes with a method of the class |

A suggestion method takes `(sender, String input)`, `(sender)` or nothing, and returns a `List<String>` or a
`List<Suggestion>`.

## On the command

| Annotation | Builder |
|---|---|
| `@Description` | `description` |
| `@Permission` | `permission` |
| `@Alias` | `aliases` |
| `@Usage` | `usage` |
| `@Requires(MyRequirement.class)` | `requires` |
| `@Async` | `async` |
| `@TakeOver` | `takeOverLabel` |

On a `@Command` class they go on the class, not on its `@Execute` method; on a `@Subcommand` or a `@Command`
method, they apply to it. `@TakeOver` is for root commands only: a subcommand has no label of its own.

## Your own values

A requirement of `@Requires` is created by its constructor without arguments, unless you give an instance.
An injector gives a parameter of your own type, such as a service or the sender's profile:

```java
Annotations.of(commands)
        .requirement(InArena.class, new InArena(arenas))
        .injector(Profile.class, context -> profiles.get(context.sender()))
        .register(new ArenaCommands());
```

## Checked at registration

Everything is checked by `register`, before anything reaches the host. An error is an
`InvalidCommandException` that names the method, `WarpCommand#set(Player, String, int)`, and the parameter at
fault. When one command is wrong, none of the objects is registered.

Among what is refused: a method without a sender parameter, an argument without a type, a `@Default` the type
cannot read, a required argument after an optional one, `@Greedy` on anything but the last `String`, a `@Range`
that does not fit the type, a `@Suggest` method that does not exist or returns something else, two methods for
the same path, a requirement that cannot be created. An `@Execute` that narrows the sender type, such as `Player`, is refused next to subcommands: the
sender type of a command also guards its subcommands. Put the narrowed executor in a subcommand.

The methods are called through method handles. What they throw reaches the failure handler as it was thrown,
not wrapped.
