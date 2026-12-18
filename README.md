# CommandsAPI

[![Maven Central](https://img.shields.io/maven-central/v/dev.traqueur.commands/core?label=Maven%20Central)](https://central.sonatype.com/namespace/dev.traqueur.commands)
[![CI](https://github.com/Traqueur-dev/CommandsAPI/actions/workflows/ci.yml/badge.svg)](https://github.com/Traqueur-dev/CommandsAPI/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Java 21+](https://img.shields.io/badge/Java-21%2B-orange)

**Typed commands written once, with the same behaviour on Bukkit, Paper, Velocity and Discord.**

```java
Parameter<Player> target = Parameter.required("target", Player.class);
Parameter<Integer> amount = Parameter.optional("amount", ArgumentTypes.integer(1, 64), 1);

commands.register(Command.<CommandSender>named("give")
        .permission("shop.give")
        .argument(target)
        .argument(amount)
        .executes(context -> context.get(target).getInventory()
                .addItem(new ItemStack(Material.DIAMOND, context.get(amount))))
        .build());
```

`/give Steve 100` answers:

```
100 is too large: the maximum is 64.
```

A command is a tree of typed parameters, written as a builder, a class or annotated methods. The core parses
the arguments, checks the permission and the requirements, completes what the sender types and sends the
messages; the platform only connects it to its host. On Paper and Velocity the same command becomes Brigadier
nodes, and on Discord a slash command whose options Discord checks itself.

[![A 36-second demo: one /remind command, the same error and the same answer on Paper, Velocity and Discord](docs/media/commandsapi.jpg)](https://github.com/Traqueur-dev/CommandsAPI/raw/main/docs/media/commandsapi.mp4)

[Watch the 36-second demo](https://github.com/Traqueur-dev/CommandsAPI/raw/main/docs/media/commandsapi.mp4)

## Installation

CommandsAPI is on Maven Central and needs Java 21. Pick the platform of your host; it brings the core with it.

Gradle (Kotlin DSL):

```kotlin
dependencies {
    implementation(platform("dev.traqueur.commands:bom:6.0.0"))
    implementation("dev.traqueur.commands:platform-bukkit")
    // or platform-velocity, platform-jda; addons: addon-brigadier, addon-annotations, addon-adventure
}
```

Maven:

```xml
<dependency>
    <groupId>dev.traqueur.commands</groupId>
    <artifactId>platform-bukkit</artifactId>
    <version>6.0.0</version>
</dependency>
```

A Minecraft plugin shades the library: relocate `fr.traqueur.commands`. First time?
[Getting started](docs/getting-started.md) writes a Paper plugin with its first command. Upgrading from 5.x?
See [MIGRATING.md](MIGRATING.md).

## Why not the host's API directly?

Bukkit gives a label and an array of strings, Brigadier a tree of nodes, and Discord the options of an
interaction. On each, a plugin parses its numbers, checks its permissions, answers its errors and completes
its arguments again, in a different way. CommandsAPI is that layer, written once: a typed model of the
commands, one dispatcher, and messages with keys. The behaviour comes from the core, so a platform suite checks
that every platform gives the same result.

## What it does

**Write a command**
- a builder, a class extending `CommandDefinition`, or annotated methods; the three give the same command;
- subcommands, aliases, descriptions and usages;
- typed parameters, read with `context.get(parameter)`, or by name.

→ [Commands](docs/commands.md) · [Annotations](docs/annotations.md)

**Typed arguments**
- whole numbers and decimals with ranges, booleans, choices, enums, UUIDs and durations;
- players, worlds, servers, Discord users, roles and channels from the platforms;
- optional arguments with defaults, greedy text, suggestions, and your own types.

→ [Arguments](docs/arguments.md)

**Who may run it**
- permissions, which also hide the command from those without them;
- sender types: players only, Discord servers only;
- requirements with their own message.

→ [Permissions and requirements](docs/permissions.md)

**Messages**
- every message has a key and values; give your texts, per locale;
- MiniMessage with `addon-adventure`, with what the sender typed escaped;
- a failure handler decides what each failure sends.

→ [Messages](docs/messages.md)

**Every host**
- Bukkit, Spigot, Paper and Folia: the command map, or Brigadier nodes on Paper;
- Velocity, with Brigadier;
- Discord slash commands with JDA, sent to Discord only when they change.

→ [Bukkit and Paper](docs/bukkit.md) · [Velocity](docs/velocity.md) · [Discord](docs/discord.md)

**Your own platform**
- a platform implements a few methods; parsing, checks, completion and messages come from the core;
- `platform-tck` runs the same scenarios as the bundled platforms.

→ [Writing a platform](docs/custom-platform.md)

## Known limits

- **Paper builds its command tree once the plugins are enabled.** With Brigadier, a command registered later
  answers after the next `/minecraft:reload`.
- **Velocity cannot give a taken label back** to the command that held it.
- **Discord**: the manager owns every slash command of its scope; aliases are separate slash commands, which
  count towards Discord's 100; a command with subcommands runs only them, two levels deep at most.
- **Adventure components** need a platform that provides audiences: Paper and Velocity do, Spigot does not and
  gets the plain text.
- **Tested versions**: the Spigot and Paper 26.3 API (servers from 1.20.5), the Velocity 4.4 API (proxies from
  3.3), JDA 6.1.

## Contributing

Issues and pull requests are welcome. `./gradlew build` runs the tests of every module, the Javadoc and the
architecture check; the Bukkit and Velocity tests run on Java 25, which Gradle downloads if needed. The
`examples/` folder holds a Spigot plugin, a Paper plugin, a Velocity plugin and a Discord bot, compiled by every
build.

## License

[MIT](LICENSE)
