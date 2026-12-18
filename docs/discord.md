# Discord

`platform-jda` turns the commands into slash commands of a [JDA](https://github.com/discord-jda/JDA) bot. The
commands are the same as on Minecraft: the same builder, annotations, types and messages.

```java
JDA jda = JDABuilder.createLight(token).build().awaitReady();

CommandManager<JdaSender> commands = JdaCommands.create(jda);             // global commands
// CommandManager<JdaSender> commands = JdaCommands.create(jda, guildId); // one guild, shown at once

commands.register(Command.<JdaSender>named("ping")
        .description("Measures the latency of the bot")
        .executes(context -> context.sender().reply("Pong: " + jda.getGatewayPing() + " ms"))
        .build());
```

`JdaCommands.builder(jda)` installs addons or gives the bot's texts, as on the other platforms. Global commands
can take a while to appear in Discord; the commands of one guild appear at once, which suits a bot under
development.

## How the commands are sent

- The commands go to Discord in one request, a moment after the last registration (one second by default), and
  only if they changed: a bot that restarts with the same commands sends nothing.
- The manager owns every slash command of its scope, global or of its guild, and removes the others. The
  commands of the context menus are kept.
- A slash command the manager does not have is left to the bot's other listeners.

## The tree

| Library | Discord |
|---|---|
| root command | slash command, one per label: Discord has no aliases |
| child without children | subcommand |
| child with children | group of subcommands |
| parameter | option of the type of its [shape](arguments.md#shapes); `User`, `Member`, `Role`, the channels and attachments are native options |
| description | description; `/<path>` when there is none |

What Discord refuses is refused at registration, with an `InvalidCommandException` naming the command:

- names of 1 to 32 lowercase letters, digits, `-`, `_` or apostrophes;
- subcommands two levels deep at most;
- 25 subcommands or options per command, each alias counting as one, descriptions of 100 characters, 100
  commands per scope.

Discord runs only the subcommands of a command that has some: the executor of such a command is never reached.

## Senders and replies

`JdaSender` is a `GuildSender`, with the member and the guild, or a `PrivateSender` in the bot's direct
messages.

```java
Command.<JdaSender>named("warn")
        .senderType(GuildSender.class)   // shown in guilds only
        .argument("member", Member.class)
        .argument(Parameter.required("reason", String.class).asGreedy())
        .metadata(Discord.EPHEMERAL, true)
        .executes(context -> {
            Member member = context.get("member");
            String reason = context.get("reason");
            context.sender().reply("Warned " + member.getAsMention() + ": " + reason);
        })
```

- `reply(String)` and `reply(MessageCreateData)` answer the interaction; the next replies are follow-up messages.
- `Discord.EPHEMERAL` shows the replies of a command and its subcommands to the sender only. The library's own
  messages, such as a refused permission, are always ephemeral.
- `Discord.NSFW` marks a root command as age-restricted.
- Discord waits three seconds for an answer. An `async()` command has its answer deferred before it runs, on a
  virtual thread: it then has fifteen minutes.

## Permissions

By default, a permission is the name of a Discord `Permission`, such as `BAN_MEMBERS`, which the member must
have in the channel. The permission of a root command is sent to Discord, which hides the command from the
members without it, and a permission that is not a Discord one is refused at registration. Outside a guild, no
one has a permission.

A bot can give its permissions another meaning:

```java
JdaPermissions byRole = (sender, permission) -> sender instanceof GuildSender guild
        && guild.member().getRoles().stream().anyMatch(role -> role.getName().equals(permission));

CommandManager<JdaSender> commands = JdaCommands.builder(JdaPlatform.builder(jda)
                .permissions(byRole)
                .build())
        .build();
```

`JdaPlatform.builder(jda)` also sets the guild, the SLF4J logger, the executor of the async commands and the delay
before the commands are sent.

`JdaRequirements.inGuild(id)` and `hasRole(id)` are the platform's requirements.

## Languages

The library's messages are looked up in the language of the user's Discord client: give a
[`MessageSource`](messages.md#translations) that reads the locale to answer each user in theirs.

The [jda-bot example](../examples/jda-bot) has a builder command, subcommands, a guild-only command and an
annotated one.
