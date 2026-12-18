# Permissions and requirements

Three things decide who may run a command. Each is checked on the whole path: the permission of `admin` also
guards `admin reload`.

## Permissions

```java
Command.<CommandSender>named("ban").permission("moderation.ban")
```

- A sender without the permission is refused with `command.no-permission`.
- The command is hidden from them: left out of the completions and, where the host can, of the command list.
- What a permission means is the platform's: a permission node on Bukkit and Velocity, a Discord permission
  name such as `BAN_MEMBERS` on Discord, unless the bot gives its own ([Discord](discord.md#permissions)).

## Sender types

```java
Command.<CommandSender>named("heal").senderType(Player.class)
```

The console, or any sender that is not a `Player`, is refused with `command.wrong-sender`: "Only a player can
use this command." The platform names the type: `player`, `console`, `server member`.

On Discord, `senderType(GuildSender.class)` is a command for servers only; Discord then hides it in direct
messages. With annotations, the type of the first parameter is the sender type.

## Requirements

A requirement is any other condition, with the message the sender reads when it fails:

```java
static final MessageKey NOT_IN_ARENA = MessageKey.of("myplugin.not-in-arena");

Requirement<CommandSender> inArena = Requirement.of(
        sender -> sender instanceof Player player && arenas.contains(player),
        NOT_IN_ARENA.message());

Command.<CommandSender>named("leave").requires(inArena)
```

A class can implement `Requirement` to build its message from the sender, with `failure(sender)`, and
`and(...)`, `or(...)` and `negate(message)` combine them. Without a message, the sender reads `requirement.failed` with the requirement's
name.

The platforms give theirs:

| Platform | Requirements |
|---|---|
| Bukkit | `BukkitRequirements.inWorld(world)`, `inZone(corner, opposite)`, `inZone(world, x1, z1, x2, z2)` |
| Velocity | `VelocityRequirements.onServer(name)` |
| Discord | `JdaRequirements.inGuild(id)`, `hasRole(id)` |

## Order of the checks

For each command of the path, from the root: the sender type, the permission, then the requirements. Then the
arguments are read. The first failure is the one the sender reads.
