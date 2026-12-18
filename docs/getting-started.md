# Getting started

A Paper plugin with one command, in a few minutes. Then the examples, which go further.

## 1. Add CommandsAPI

Java 21 or later for the library; the Paper 26 API itself is built for Java 25, so a plugin compiled against
it needs a Java 25 toolchain. The plugin shades the library, relocated so that two plugins never share one copy.

```kotlin
plugins {
    java
    id("com.gradleup.shadow") version "9.2.2"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.277-stable")
    implementation(platform("dev.traqueur.commands:bom:6.0.0"))
    implementation("dev.traqueur.commands:platform-bukkit")
    implementation("dev.traqueur.commands:addon-brigadier")
}

tasks.shadowJar {
    relocate("fr.traqueur.commands", "com.example.myplugin.libs.commands")
}
```

The platforms find their optional support by the names of its classes; the relocation rewrites those names
too. Neither Paper nor the addon becomes a dependency of the platform. The Brigadier addon itself needs Paper:
a plugin that also runs on Spigot installs it only on Paper ([Bukkit and Paper](bukkit.md#paper-and-brigadier)).

## 2. Write the plugin

```java
public final class MyPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        CommandManager<CommandSender> commands = BukkitCommands.builder(this)
                .install(Brigadier.addon())
                .build();

        Parameter<Player> target = Parameter.required("target", Player.class);
        Parameter<Integer> amount = Parameter.optional("amount", ArgumentTypes.integer(1, 64), 1);

        commands.register(Command.<CommandSender>named("give")
                .description("Gives diamonds to a player")
                .permission("myplugin.give")
                .argument(target)
                .argument(amount)
                .executes(context -> {
                    Player player = context.get(target);
                    player.getInventory().addItem(new ItemStack(Material.DIAMOND, context.get(amount)));
                    context.sender().sendMessage("Gave " + context.get(amount) + " diamonds to " + player.getName());
                })
                .build());
    }
}
```

The `plugin.yml` lists no command: the platform registers them itself. Register them in `onEnable`, where Paper
reads them to build its command tree.

## 3. Run it

`./gradlew shadowJar`, put the jar in `plugins/` and start the server. In game:

- `/give Steve 3` gives three diamonds;
- `/give Steve 100` is refused by the client, which knows the range from the Brigadier node;
- `/give` alone is incomplete, and `/give Nobody` finds no player: Brigadier says so, in the player's language;
- a player without `myplugin.give` neither sees nor runs the command.

## Next

- Write the command as a [class](commands.md#classes) or with [annotations](annotations.md).
- Give your own [texts](messages.md) to the messages.
- The same code on [Velocity](velocity.md) or [Discord](discord.md).
- The `examples/` folder of the repository: a Spigot plugin with annotated commands, a Paper plugin with
  MiniMessage, a Velocity plugin and a Discord bot.

## When a command does not answer

- **Not found on Paper**: it was registered after the plugins were enabled. Register in `onEnable`, or run
  `/minecraft:reload`.
- **Another plugin answers**: the label was already taken, and a warning says so in the log. Call
  `takeOverLabel()` to take it, or choose another label.
- **Nothing happens on Discord**: global commands take a moment to show; use the commands of one guild while you
  develop (`JdaCommands.create(jda, guildId)`).
- **An exception in the log**: an exception in the executor is logged with its cause, and the sender reads the
  `command.execution-failed` message.
