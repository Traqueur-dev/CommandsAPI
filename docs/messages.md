# Messages

Every text the library sends has a key, and every key has an English text. Change a text, translate it or
replace the failure it answers.

## Changing the texts

```java
BukkitCommands.builder(plugin)
        .messages(MessageSource.of(Map.of(
                "command.no-permission", "&cYou cannot do that.",
                "number.too-large", "&c{input} is more than {max}.")))
        .build();
```

A key you leave out keeps its text. The texts are looked up in your source, then in the addons', the
platform's and the core's. Load them from a file you ship with the plugin, such as a `messages.yml` read into a
map.

## Translations

`MessageSource` receives the language of the sender: the client's language for a Minecraft player, the Discord
client's for a user, `Locale.ROOT` for the console.

```java
MessageSource french = MessageSource.of(frenchTexts);
MessageSource english = MessageSource.of(englishTexts);

MessageSource texts = (key, locale) -> locale.getLanguage().equals("fr")
        ? french.text(key, locale)
        : english.text(key, locale);
```

`orElse(fallback)` chains two sources: `french.orElse(english)`.

## Keys

The core's keys, in `MessageKeys`:

| Key | English text |
|---|---|
| `command.unknown` | Unknown command: {label}. |
| `command.no-permission` | You do not have the permission to use this command. |
| `command.wrong-sender` | Only a {sender} can use this command. |
| `command.usage` | Usage: {usage} |
| `command.execution-failed` | An error occurred while running this command. |
| `requirement.failed` | You cannot use this command now ({requirement}). |
| `argument.invalid` | '{input}' is not a valid argument. |
| `integer.invalid` | '{input}' is not a whole number. |
| `decimal.invalid` | '{input}' is not a number. |
| `number.too-small` | {input} is too small: the minimum is {min}. |
| `number.too-large` | {input} is too large: the maximum is {max}. |
| `boolean.invalid` | '{input}' is neither true nor false. |
| `choice.invalid` | '{input}' is not one of: {choices}. |
| `uuid.invalid` | '{input}' is not a UUID. |
| `duration.invalid` | '{input}' is not a duration, such as 1h30m. |

The platforms add theirs, in `BukkitMessageKeys`, `VelocityMessageKeys` and `JdaMessageKeys`: the players,
worlds, servers, users, roles and channels not found, and their requirements. A placeholder without a value is
left as it is written.

Your own types and requirements create their keys with `MessageKey.of("myplugin.something")`, and give their
text in your source.

## Failures

What the sender reads after a failure is decided by a `FailureHandler`. Replace one case and keep the others:

```java
BukkitCommands.builder(plugin)
        .failures(FailureHandler.<CommandSender>defaults()
                .on(CommandFailure.UnknownCommand.class, (sender, failure) -> Optional.empty())
                .on(CommandFailure.ExecutionFailed.class, (sender, failure) -> {
                    reportToSentry(failure.cause());
                    return Optional.of(MessageKeys.EXECUTION_FAILED.message());
                }))
        .build();
```

| Failure | When |
|---|---|
| `UnknownCommand` | the label is not a command of the manager |
| `WrongSender` | the sender is not of the command's sender type |
| `NoPermission` | the sender lacks a permission of the path |
| `RequirementFailed` | a requirement of the path is not met |
| `Usage` | too many or too few arguments, or a subcommand is missing |
| `InvalidArgument` | an argument type refused the input |
| `ExecutionFailed` | the executor threw: the exception is logged |

An empty result sends nothing.

## Colours

- Bukkit and Velocity translate the `&` colour codes: `&cNo.` is red.
- With [addon-adventure](../addons/adventure), the texts are MiniMessage: `<red>No.</red>`. The values put in
  the placeholders are escaped, so a player's name cannot inject tags. Paper and Velocity send components;
  Spigot sends the plain text.

```java
BukkitCommands.builder(plugin).install(Adventure.miniMessage()).build();
```

A `MessageRenderer` of your own turns a text and its values into what is sent, for another format.
