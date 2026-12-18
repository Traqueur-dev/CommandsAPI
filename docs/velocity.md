# Velocity

`platform-velocity` registers the commands in the proxy's command manager.

```java
@Plugin(id = "myproxy", name = "MyProxy", version = "1.0.0")
public final class MyProxy {

    private final ProxyServer proxy;
    private final Logger logger;

    @Inject
    public MyProxy(ProxyServer proxy, Logger logger) {
        this.proxy = proxy;
        this.logger = logger;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        CommandManager<CommandSource> commands = VelocityCommands.builder(this, proxy, logger)
                .install(Brigadier.addon()) // optional: typed Brigadier nodes
                .build();
        commands.register(Command.<CommandSource>named("send")
                .permission("myproxy.send")
                .argument("player", Player.class)
                .argument("server", RegisteredServer.class)
                .executes(context -> {
                    Player player = context.get("player");
                    RegisteredServer server = context.get("server");
                    player.createConnectionRequest(server).fireAndForget();
                })
                .build());
    }
}
```

The logger is the plugin's SLF4J logger.

## Labels

Velocity has no namespaced labels, and replaces the command of a label registered again.

- A label in use is left out, with a warning, and the command keeps its other labels.
- `takeOverLabel()` takes it. Velocity does not hand out the command it replaces, so the label is not given
  back when yours is unregistered.

## Permissions

Without Brigadier, a command the sender cannot use is not hidden: Velocity would take it for an unknown command
and forward it to the backend server, which may have one of the same name. The library refuses it with its
permission message instead.

With `Brigadier.addon()`, each root command is a Brigadier command that the proxy sends to the clients: the
arguments are typed and checked by the client, as on [Paper](bukkit.md#paper-and-brigadier), and
`MessageMode.LIBRARY` keeps the library's messages. The labels follow the same rule.

## Types and requirements

| Class | Reads | Refused with |
|---|---|---|
| `Player` | a player connected to the proxy, by name, ignoring case | `velocity.argument.player.not-found` |
| `RegisteredServer` | a server of the proxy, by name | `velocity.argument.server.not-found` |

`VelocityRequirements.onServer("lobby")` is met by a player connected to that server.

## Threads and messages

`async()` runs a command on the proxy's scheduler. The texts are sent as components, with their `&` colour codes
translated; with `Adventure.miniMessage()` they are MiniMessage.
