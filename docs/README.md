# CommandsAPI documentation

- [Getting started](getting-started.md): a Paper plugin with its first command, built and run
- [Commands](commands.md): the builder, classes, subcommands, the context, async commands, registering and
  unregistering, describing the commands
- [Annotations](annotations.md): commands written as annotated methods, and what is checked at registration
- [Arguments](arguments.md): the types, optional and greedy arguments, suggestions, your own types and their shape
- [Permissions and requirements](permissions.md): who may run a command, and what they read when they cannot
- [Messages](messages.md): the keys and their texts, translation, the failure handler, MiniMessage
- [Bukkit and Paper](bukkit.md): the command map, labels in use, Brigadier on Paper, Folia, the Bukkit types
- [Velocity](velocity.md): the proxy's commands, Brigadier, the Velocity types
- [Discord](discord.md): slash commands with JDA, the sync, replies, permissions, Discord's limits
- [Writing a platform](custom-platform.md): the `Platform` interface, capabilities and addons, the platform suite

The [Javadoc](https://javadoc.io/doc/dev.traqueur.commands/core) is the complete reference;
[MIGRATING.md](../MIGRATING.md) maps the 5.x API to 6.0.
