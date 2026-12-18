# Changelog

Every minor version ships one batch of changes. Nothing changes for code that does not use the
new APIs, except where a section says otherwise.

## 6.0.0 (unreleased)

A rewrite: see the [migration guide from 5.x](MIGRATION_v5_to_v6.md).

### Added

- A new core: an immutable command model (`CommandNode`) written with a builder (`Command.named`), a
  class (`CommandDefinition`) or annotations, and one dispatcher shared by every platform. Typed
  parameters (`Parameter`, read with `context.get(parameter)` or by name), argument types with
  ranges and a shape the hosts read (`ArgumentType`, `ArgumentTypes`), suggestions, requirements
  that fail with a message, sender types, asynchronous commands, metadata for platforms and
  addons, and a description of the commands (`CommandManager#describe`). Every message has a key
  (`MessageKeys`) and its text comes from a `MessageSource`, given the locale of the sender; a
  `FailureHandler` decides what each failure sends. A platform implements `Platform` and declares
  the capabilities it gives to the addons; an addon (`Addon`) installs itself on the manager's
  builder.
- `platform-bukkit` on the 6.0 core (package `fr.traqueur.commands.bukkit`):
  `BukkitCommands.create(plugin)` registers the commands in the command map, under
  `<plugin>:<label>` too. A label held by another command stays with it, unless the command calls
  `takeOverLabel()`: the holder keeps its namespaced label and gets the plain one back when the
  command is unregistered. A command is hidden from the players who cannot use it, and the online
  players receive the new command tree after each change. Asynchronous commands run on the Bukkit
  scheduler, or on Folia's.
- Bukkit types for `Player` (exact name, hidden players left out), `OfflinePlayer` (players known
  to the server, never looked up online) and `World`; requirements `BukkitRequirements.inWorld`
  and `inZone`. Their texts are keys of `BukkitMessageKeys`.
- On Paper, `BukkitCommands.builder(plugin).install(Brigadier.addon())` hands the commands to
  Paper as Brigadier nodes: players and worlds are vanilla arguments (a player is a single-player
  selector, and a player hidden from the sender is not found). Paper builds its command tree once
  the plugins are enabled and on each `/minecraft:reload`: a command whose label is new after that
  answers from the next reload, and an unregistered command stays hidden until then. Paper decides
  who holds a label: a label another command holds stays with it. Without the addon, or on Spigot,
  the commands go to the command map. Neither the Paper API nor the addon is a dependency of
  `platform-bukkit`.
- On Velocity, `VelocityCommands.builder(plugin, proxy, logger).install(Brigadier.addon())`
  registers each label as a Brigadier command of the proxy, under the same label rules as without
  the addon. The addon is not a dependency of `platform-velocity`.
- `platform-bukkit` compiles against the Spigot 26.3 API, still for Java 21: it runs on the servers
  from 1.20.5 on. Its tests run on Paper 26.3 with MockBukkit, on Java 25.
- `platform-velocity` on the 6.0 core (package `fr.traqueur.commands.velocity`):
  `VelocityCommands.create(plugin, proxy, logger)`. A label in use is left to its command unless
  the command calls `takeOverLabel()`; Velocity cannot give a taken label back. Types for `Player`
  and `RegisteredServer`, requirement `VelocityRequirements.onServer`, texts in
  `VelocityMessageKeys`. Compiled against the Velocity 4.4 API, for Java 21: it runs on Velocity
  3.3 and later.
- `platform-jda` on the 6.0 core (package `fr.traqueur.commands.jda`): `JdaCommands.create(jda)`, or
  `create(jda, guildId)` for the commands of one guild. A root command is a slash command per label,
  a child a subcommand or a group, and a parameter an option of the type of its shape (bounded
  numbers, choices, users, members, roles, channels, attachments), resolved by Discord. Discord's
  limits are checked at `register`. The commands go to Discord in one request after a burst of
  changes, and only when they changed; the manager owns the slash commands of its scope and keeps
  the context menus. The sender is a `JdaSender` (`GuildSender`, `PrivateSender`) that replies to
  the interaction; `Discord.EPHEMERAL` hides the replies from the others, and the messages of the
  library are always ephemeral. An asynchronous command is deferred once its checks pass. The
  permissions are Discord's, sent to Discord as the default permissions of the command, unless the
  platform is given its own `JdaPermissions`. Requirements `JdaRequirements.inGuild` and `hasRole`,
  texts in `JdaMessageKeys`.
- A platform suite harness tells whether its host has commands of other plugins
  (`TckHarness#hasForeignCommands()`) and completes the names of subcommands
  (`TckHarness#completesSubcommands()`); the scenarios that need them are skipped otherwise.
- `addon-brigadier` (package `fr.traqueur.commands.brigadier`): `Brigadier.addon()` registers the
  commands as Brigadier nodes on a platform that provides a `BrigadierBridge`, and refuses to
  install on one that does not. In `MessageMode.STRICT` (the default) every parameter is a typed
  node: the client refuses a wrong number or boolean before sending it, a command the sender
  cannot use is hidden and answers as unknown, and a platform can give a type of its own a native
  node (`NativeArgument`) whose resolved value reaches the command. In `MessageMode.LIBRARY` each
  command takes the rest of the line and the library answers with its own messages, as on a
  command map. Both modes run behind `execute … run`. A node a host keeps after its command is
  unregistered hides itself, and shows again if the command comes back.
- `addon-annotations` rewritten on the 6.0 core: `Annotations.of(manager).register(objects)`. A
  class annotated with `@Command` is one root command: `@Execute` runs it, `@Subcommand("admin
  reset")` adds a subcommand by its path. In a class without `@Command`, each method annotated
  with `@Command` is a command. The first parameter of a method is always the sender, and its
  type sets who may run the command; a `CommandContext` and the types of an injector
  (`Annotations#injector`) may come anywhere after it. One annotation is one call of the builder:
  `@Description`, `@Permission`, `@Alias`, `@Usage`, `@Requires`, `@Async`, `@TakeOver`; on the
  arguments `@Arg`, `@Default`, `@Greedy`, `@Range`, `@Suggest`, and `Optional<T>`. Everything is
  checked at `register`, with the method and the parameter at fault, and nothing is registered
  when a command is wrong. The methods are called through method handles: what they throw reaches
  the failure handler unwrapped.
- `addon-adventure` rewritten on the 6.0 core: `Adventure.miniMessage()` (or with the plugin's
  own `MiniMessage`) renders the texts in MiniMessage, and the values of a message, such as what
  the sender typed, are escaped. The components go to the sender's audience, which the platform
  provides as an `AudienceProvider`: Paper and Velocity do. Elsewhere, such as on Spigot, a
  warning is logged and the senders read the plain text.
- An addon may wrap the platform's message sink (`InstallContext#sink`).
- A platform suite harness installs addons on the manager of each scenario
  (`TckHarness#configure`). The order of the suggestions is the host's: the suite compares them
  as a set.
- A platform suite scenario adapts to a host that cannot give a taken label back
  (`TckHarness#restoresTakenLabels()`).
- A platform gives the texts of its own keys (`Platform#texts()`), asked after the plugin's and
  the addons' texts, before the core's.

### Changed

- Published on Maven Central under `dev.traqueur.commands`, signed: `core`, `platform-bukkit`
  (was `platform-spigot`), `platform-velocity`, `platform-jda`, `addon-brigadier`, `addon-annotations` (was
  `annotations-addon`), `addon-adventure` (was `adventure-addon`) and `bom`. The GroupeZ
  repository no longer receives new versions.
- Java packages and module names stay `fr.traqueur.commands`.

### Removed

- The 5.x API of the core (packages `fr.traqueur.commands.api` and `fr.traqueur.commands.impl`):
  `CommandManager<T, S>`, `Command`, `CommandBuilder`, `Arguments`, `ArgumentConverter`,
  `TabCompleter`, `Requirement`, `MessageHandler`, `MessageFormatter` and `CommandPlatform`. The
  migration guide maps each to its 6.0 replacement.
- The 5.x JDA API (`CommandManager`, `Command`, `JDAPlatform`, `JDAInteractionContext`,
  `JDAArguments` and the requirements of `fr.traqueur.commands.jda.requirements`).
- The 5.x Velocity API (`CommandManager`, `Command`, `VelocityExecutor`, `VelocitySenderResolver`
  of `fr.traqueur.commands.velocity`): `platform-velocity` no longer depends on `addon-adventure`.
- `ComponentMessageFormatter` and `ComponentMessages` of the 5.x Adventure addon: see
  `addon-adventure` above.
- The 5.x annotations (`AnnotationCommandProcessor`, `@CommandContainer`, `@Infinite`,
  `@TabComplete`): see `addon-annotations` above. `@Infinite` is `@Greedy`, `@TabComplete` is
  `@Suggest`.
- `platform-paper` and the 5.x Bukkit API (package `fr.traqueur.commands.spigot`): Paper is
  `platform-bukkit` with `addon-brigadier`.
- `Updater` and its settings: Maven Central and dependency tools report new versions.

## 5.7.0

### Added

- Annotations: `@Default("value")` makes an argument optional with a value used when it is left
  out, converted by the parameter type's converter (on an `Optional` parameter, the value is
  wrapped). An invalid default on a primitive parameter is refused at registration.
  `Optional<T>` parameters, already supported, are now documented.
- `CommandManager#describe()` returns a public tree of `CommandDescription` / `ArgumentDescription`
  records (name, path, aliases, description, usage, permission, in-game only, required and optional
  arguments, subcommands) to generate a plugin's command documentation.

## 5.6.0

### Added

- **`platform-paper`**: registers commands through Paper's Brigadier API (`LifecycleEvents.COMMANDS`).
  Typed arguments become Brigadier nodes (numbers, boolean, word, greedy string; a type with a
  custom converter becomes a word with its tab completer's suggestions), permission and
  requirements become the node's `requires`, and messages can be components
  (`setComponentFormatter`). Compiled against the Paper API 1.21.4 (Java 21), tested on Paper
  1.21.4 and 26.3. See the README for what happens to commands added or removed after startup.
- `BrigadierCommandTree`, the platform-neutral translation of a manager's commands into Brigadier
  nodes.
- `CommandManager#getConverter(Class)`.
- `paper-test-plugin`, a test plugin for the Paper platform.

### Fixed

- `ComponentMessageFormatter.miniMessage(...)`: the `<arg>`, `<requirement>` and `<usage>` tags are
  known for every key, empty when the key has no such value, instead of being shown as typed.

## 5.5.0

### Added

- **Messages as `Component`** on Paper and Velocity: `manager.setComponentFormatter(...)` with a
  `ComponentMessageFormatter<S>`, which receives the `MessageKey` and the values (`arg`,
  `requirement`, `usage`) apart, and whose component is sent as a component, click and hover
  events included. `ComponentMessageFormatter.miniMessage(...)` reads MiniMessage templates, from a
  function or from a `MessageHandler`.
- New `adventure-addon` module holding it (`ComponentMessages.install` for other Adventure
  platforms); the Velocity platform depends on it.
- Core: `MessageKey`, `MessageDispatcher` and `CommandManager#setMessageDispatcher` /
  `#sendMessage(receiver, key, text, values)`, the platform-neutral hook the component formatter
  uses. `MessageHandler#getMessage(MessageKey)` gives the text of a key.

Without a component formatter or a dispatcher, messages are sent exactly as in 5.4.0.

## 5.4.0

### Changed

- **No network call when a manager is created.** The `CommandManager` constructor no longer calls
  `Updater.checkUpdates()`; call it yourself to check for a newer version. Visible change: the
  "CommandsAPI is up to date" line is no longer logged at startup.
- `-Dcommands.updater=false` turns the update check off, even when a plugin calls it.
- The update check compares versions as versions: a local version newer than the published one
  (a snapshot, a build named after a commit) is no longer announced as outdated, and a failed
  check announces nothing.

### Added

- `CommandManager#unregisterAll()` removes every command the manager registered, with their
  aliases and subcommands, for the shutdown of a plugin. Commands of other managers stay.
- `Requirement#name()` fills `%requirement%` in the generic requirement message, instead of the
  class name. It defaults to the simple class name, so existing messages read the same. A
  non-empty `errorMessage()` is still sent as-is.

### Fixed

- Spigot: unregistering a command now removes it from the command map's known commands, under
  its label, aliases and namespaced forms. It used to be marked as unregistered but kept
  answering.
- Spigot and Velocity: unregistering a label that another plugin holds (because this manager did
  not get it) no longer removes that plugin's command.
