# CommandsAPI

**CommandsAPI** is a Java library for typed commands that behave the same on every platform: Bukkit, Spigot
and Paper servers, Velocity proxies and Discord bots (JDA). You write a command once, as a builder, a class or
annotated methods. The core parses its arguments, checks its permission and requirements, completes it and
sends its messages. The platform only connects it to its host.

https://github.com/user-attachments/assets/564621ab-6713-4bd9-bdbe-365e8754abd7

> Coming from 5.x? Read the [migration guide](MIGRATION_v5_to_v6.md): 6.0 is a rewrite, with new coordinates.

---

## Modules

All modules are published on Maven Central under the group `dev.traqueur.commands`. Their Java packages stay
`fr.traqueur.commands`.

| Artifact | What it is |
|---|---|
| `core` | The command model, the argument types, the requirements, the messages and the dispatcher. It depends on nothing. |
| `platform-bukkit` | Bukkit, Spigot and Paper (1.20.5 and later), with Folia. |
| `platform-velocity` | Velocity 3.3 and later. |
| `platform-jda` | Discord slash commands with JDA 6. |
| `addon-brigadier` | Registers the commands as Brigadier nodes (Paper, Velocity). |
| `addon-annotations` | Commands written as annotated methods. |
| `addon-adventure` | Messages written in MiniMessage, sent as Adventure components. |
| `platform-tck` | The JUnit suite every platform passes, for your own platform. |
| `bom` | Aligns the versions of the modules. |

An addon depends on the core alone. A platform provides what an addon needs (Paper and Velocity provide
Brigadier and the Adventure audiences), and the platform does not depend on the addon: it loads that support
only when a manager installs the addon.

---

## Installation

Java 21 or later.

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation(platform("dev.traqueur.commands:bom:6.0.0"))
    implementation("dev.traqueur.commands:platform-bukkit") // or platform-velocity, platform-jda
    // optional
    implementation("dev.traqueur.commands:addon-brigadier")
    implementation("dev.traqueur.commands:addon-annotations")
    implementation("dev.traqueur.commands:addon-adventure")
}
```

### Maven

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>dev.traqueur.commands</groupId>
            <artifactId>bom</artifactId>
            <version>6.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <dependency>
        <groupId>dev.traqueur.commands</groupId>
        <artifactId>platform-bukkit</artifactId>
    </dependency>
</dependencies>
```

> ⚠️ A Minecraft plugin shades the library: **relocate** `fr.traqueur.commands`, so that two plugins do not
> share one copy. The platforms find their optional support by class name, which relocation rewrites as well.

---

## Creating the manager

A `CommandManager` holds the commands of a plugin or a bot. Create it once, at start-up.

```java
// Spigot: the command map
CommandManager<CommandSender> commands = BukkitCommands.create(this);

// Paper: Brigadier nodes, and messages in MiniMessage
CommandManager<CommandSender> commands = BukkitCommands.builder(this)
        .install(Brigadier.addon())
        .install(Adventure.miniMessage())
        .build();

// Velocity
CommandManager<CommandSource> commands = VelocityCommands.builder(this, proxy, logger)
        .install(Brigadier.addon())
        .build();

// Discord, global commands or the commands of one guild
CommandManager<JdaSender> commands = JdaCommands.create(jda);
CommandManager<JdaSender> commands = JdaCommands.create(jda, guildId);
```

The builder also takes the texts of the messages (`messages`), the failure handler (`failures`) and argument
types (`argumentType`).

---

## Writing a command

The three ways to write a command produce the same command and give the same result on every platform.

### Builder

```java
Parameter<Player> target = Parameter.required("target", Player.class);
Parameter<Integer> amount = Parameter.optional("amount", ArgumentTypes.integer(1, 64), 1);

commands.register(Command.<CommandSender>named("give")
        .description("Gives diamonds")
        .permission("shop.give")
        .argument(target)
        .argument(amount)
        .executes(context -> context.get(target).getInventory()
                .addItem(new ItemStack(Material.DIAMOND, context.get(amount))))
        .build());
```

`context.get(parameter)` is typed. `context.get("amount")` reads a value by name.

### Class

```java
final class GiveCommand extends CommandDefinition<CommandSender> {

    private final Parameter<Player> target = required("target", Player.class);
    private final Parameter<Integer> amount = optional("amount", ArgumentTypes.integer(1, 64), 1);

    GiveCommand() {
        super("give");
        description("Gives diamonds");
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

### Annotations (`addon-annotations`)

```java
@Command("warp")
@Description("Lists the warps")
final class WarpCommand {

    @Execute
    void list(CommandSender sender) { ... }

    @Subcommand("set")
    @Permission("warp.set")
    void set(Player sender, String name, @Range(min = 0, max = 10) @Default("0") int cost) { ... }

    @Subcommand("go")
    void go(Player sender, @Suggest("names") String name) { ... }

    List<String> names(CommandSender sender, String input) { ... }
}

Annotations.of(commands).register(new WarpCommand());
```

The first parameter is the sender: its type sets who may run the command. Every method is checked at
`register`. A mistake names the method and the parameter at fault, and nothing is registered. Compile with
`-parameters` to name the arguments after the Java parameters, or name them with `@Arg("name")`.

```kotlin
tasks.withType<JavaCompile>().configureEach { options.compilerArgs.add("-parameters") }
```

---

## Arguments

- **Types**:
  - `ArgumentTypes` gives words, greedy strings, bounded integers and decimals, booleans, UUIDs, durations,
    enums and choices;
  - a platform adds its own: `Player`, `OfflinePlayer` and `World` on Bukkit; `Player` and `RegisteredServer`
    on Velocity; `User`, `Member`, `Role`, channels and attachments on Discord;
  - a parameter of one of these classes needs no type.
- **Optional, greedy**:
  - `Parameter.optional(name, type, default)`;
  - `.asGreedy()` takes the rest of the line.
- **Suggestions**:
  - `.suggests("name", SuggestionProvider.of("a", "b"))`;
  - or a type that overrides `suggest`.
- **Your own type**: implement `ArgumentType<S, T>` and register it with `argumentType(Type.class, type)` on the
  builder. Parsing returns `ParseResult.success(value)` or `ParseResult.failure(key, input)`.
  - Its `shape()` tells the hosts what the argument looks like: a word, a number range, a choice…
  - Brigadier builds its native argument from the shape, and Discord the type of its option.

---

## Who may run a command

- **`permission("node")`**: a sender without it is refused, and the command is hidden from them. The
  permission of a command also guards its subcommands.
- **`senderType(Player.class)`**: the command is for players only (`GuildSender` on Discord: for servers
  only).
- **`requires(requirement)`**: any condition, with its own message:
  - `Requirement.of(predicate, message)`;
  - or one of the platform's: `BukkitRequirements.inWorld`, `inZone`; `VelocityRequirements.onServer`;
    `JdaRequirements.hasRole`, `inGuild`.

---

## Messages

Every message the library sends has a key: `MessageKeys` for the core, `BukkitMessageKeys`,
`VelocityMessageKeys` and `JdaMessageKeys` for the platforms. Give your own texts, with their `{values}`:

```java
BukkitCommands.builder(this)
        .messages(MessageSource.of(Map.of(
                MessageKeys.NO_PERMISSION.id(), "&cYou need {permission}.",
                MessageKeys.USAGE.id(), "&7Usage: {usage}")))
        .build();
```

- A `MessageSource` receives the locale of the sender, to translate.
- The texts are looked up in this order: the plugin's, the addons', the platform's, then the core's.
- `failures(...)` replaces the failure handler, to answer a failure differently or not at all.
- With `addon-adventure`, the texts are MiniMessage. What the sender typed is escaped. The components go to the
  sender's audience on Paper and Velocity; elsewhere the plain text is sent.

---

## Labels in use, asynchronous commands, descriptions

- **Labels in use**:
  - a label another plugin, or the server, already holds is left to it;
  - `takeOverLabel()` takes it. On Bukkit, the holder keeps its namespaced label and gets the plain one back
    when the command is unregistered.
- **Asynchronous commands**: `async()` runs a command once its checks pass:
  - on Bukkit, on the scheduler (Folia's on Folia);
  - on Velocity, on the proxy's;
  - on Discord, on a virtual thread, after deferring the answer.
- **Descriptions**: `commands.describe()` describes every command and subcommand (path, aliases, usage,
  permission, arguments), for a help command or a web page.
- **Unregistering**:
  - `unregister(name)` and `unregisterAll()` remove the commands from the host;
  - `replace(command)` swaps one.

---

## Platform notes

- **Paper**:
  - with `Brigadier.addon()`, the client colours the arguments and refuses a wrong value itself, and a player
    is a vanilla selector;
  - Paper builds its command tree once the plugins are enabled: register in `onEnable`;
  - a command added later answers after the next `/minecraft:reload`.
- **Discord**:
  - a command is a slash command and its parameters are options; Discord's limits are checked at `register`;
  - the changes go to Discord in one request, and only when they changed;
  - the manager owns the slash commands of its scope; the commands of the context menus are kept;
  - Discord runs only the subcommands of a command that has some;
  - `Discord.EPHEMERAL` makes the replies of `sender.reply(...)` visible to the sender only;
  - the permissions are Discord's (`BAN_MEMBERS`…) unless the platform is given its own `JdaPermissions`.

---

## Your own platform

A platform implements `Platform<S>`:

| Method | What it says about the host |
|---|---|
| `senders()` | permission and locale of a sender |
| `messages()` | how a message is sent |
| `registrar()` | how a root command reaches the host, which calls the `Dispatcher` back |
| `scheduler()` | where asynchronous commands run |
| `logger()` | where problems are logged |

`contribute` adds argument types, `texts` the texts of its message keys, `capabilities` what it offers to
the addons. Parsing, checks, completion, messages, annotations and descriptions come from the core.

Then extend `PlatformTck` from `platform-tck` in your tests. It runs the same scenarios as Bukkit, Velocity and
JDA: registration, aliases, subcommands, permissions, requirements, arguments, exceptions, suggestions and
unregistering.

---

## Examples

`examples/` holds a Spigot plugin, a Paper plugin with Brigadier and MiniMessage, a Velocity plugin and a
Discord bot, all compiled by every build.

## Development

```bash
./gradlew build                  # tests, Javadoc, architecture check
./gradlew publishToMavenLocal    # 6.0.0-SNAPSHOT in ~/.m2
```

The Bukkit and Velocity tests run on Java 25; Gradle downloads it if needed.

## License

MIT, see [LICENSE](LICENSE).
