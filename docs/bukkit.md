# Bukkit and Paper

`platform-bukkit` runs on Spigot, Paper and their forks, Folia included. It compiles against the Spigot API and
finds Paper's and Folia's features when they are there.

```java
private CommandManager<CommandSender> commands;

@Override
public void onEnable() {
    commands = BukkitCommands.builder(this)
            .install(Brigadier.addon())        // Paper only: typed Brigadier nodes
            .install(Adventure.miniMessage()) // optional: MiniMessage texts
            .build();
    commands.register(new GiveCommand());
}

@Override
public void onDisable() {
    commands.unregisterAll();
}
```

`BukkitCommands.create(plugin)` is the same without addons. The commands are not declared in `plugin.yml`.

## Labels

Each root command is registered in the server's command map under its labels and under `<plugin>:<label>`, as
Bukkit does for its own commands.

- A label another command holds stays with it: your command keeps `<plugin>:<label>`, and a warning is logged.
- `takeOverLabel()` takes the label: the other command moves to its own namespaced label, and gets the plain one
  back when yours is unregistered.
- `unregister` and `unregisterAll` take the labels out of the map and send the command tree again to the
  players, so their completions follow.

## Paper and Brigadier

With `Brigadier.addon()`, Paper receives the commands as Brigadier nodes:

- the client completes and colours the arguments, and refuses a wrong value before sending it;
- `Player` and `World` are the vanilla arguments: a player can be given by a selector such as `@p`;
- a command the sender cannot use is hidden from them.

Paper builds its command tree when the plugins are enabled, and again on each `/minecraft:reload`: register the
commands in `onEnable`. A command registered later is only seen after a reload. A label held by another command
stays with it, whatever the label policy.

`Brigadier.addon(MessageMode.LIBRARY)` keeps the library's messages: each command takes the rest of the line
and the library answers, as without Brigadier. The commands are then not hidden, so the sender reads why one
is refused.

| Mode | Wrong value | Command not allowed | Messages |
|---|---|---|---|
| `STRICT` (default) | refused by the client | hidden, answers as unknown | Brigadier's, in the player's language; the library's for requirements and errors |
| `LIBRARY` | refused by the library | shown, refused with its message | the library's |

On Spigot, which has no Brigadier API, `build()` refuses the addon with an `IllegalStateException`. A plugin
for both installs it only on Paper:

```java
CommandManagerBuilder<CommandSender> builder = BukkitCommands.builder(this);
if (isPaper()) {
    builder.install(Brigadier.addon());
}

private static boolean isPaper() {
    try {
        Class.forName("io.papermc.paper.command.brigadier.Commands");
        return true;
    } catch (ClassNotFoundException e) {
        return false;
    }
}
```

## Threads

A command runs on the thread the server calls it on: the main thread, or the region's thread on Folia.
`async()` runs it on the scheduler's async pool, or on Folia's async scheduler. Bukkit's API is not thread-safe:
an async command goes back to the server's thread for anything that touches the world.

## Types and requirements

| Class | Reads | Refused with |
|---|---|---|
| `Player` | an online player, by exact name; the suggestions leave out the players the sender cannot see | `bukkit.argument.player.not-found` |
| `OfflinePlayer` | a player who has played on the server, by name, ignoring case; never looked up at Mojang | `bukkit.argument.player.unknown` |
| `World` | a loaded world, by name | `bukkit.argument.world.not-found` |

```java
Command.<CommandSender>named("spawn")
        .senderType(Player.class)
        .requires(BukkitRequirements.inWorld("world"))
        .requires(BukkitRequirements.inZone(world, -100, -100, 100, 100))
```

`inZone` takes two corners, or a world and two corners on the X and Z axes. The sender types are named `player`,
`console` and `command block` in `command.wrong-sender`.

## Messages

The texts are sent with their `&` colour codes translated. With `Adventure.miniMessage()`, Paper sends
components; Spigot sends their plain text, without colours.
