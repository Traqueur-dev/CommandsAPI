# Arguments

A parameter has a name, a class and an argument type, which reads the text the sender typed into a value of the
class. A parameter of a known class needs no type: the manager finds it by its class.

## Built-in types

| Class, or `ArgumentTypes` method | Reads |
|---|---|
| `String`, `word()` | one word |
| `greedyString()` | the rest of the line, spaces included |
| `int`/`Integer`, `integer()`, `integer(min, max)` | a whole number, between the bounds (included) |
| `long`/`Long`, `longNumber()`, `longNumber(min, max)` | the same, as a `long` |
| `double`/`Double`, `decimal()`, `decimal(min, max)` | a finite number |
| `float`/`Float`, `floatNumber()` | a finite `float` |
| `boolean`/`Boolean`, `bool()` | `true` or `false` |
| `UUID`, `uuid()` | a UUID in its canonical form |
| `Duration`, `duration()` | `1h30m`: numbers followed by `w`, `d`, `h`, `m`, `s` or `ms` |
| any enum, `enumeration(Type.class)` | a constant, ignoring case |
| `choice("a", "b")` | one value of a list, ignoring case |

The platforms add their classes:

| Platform | Classes |
|---|---|
| Bukkit | `Player` (online, exact name, hidden players left out), `OfflinePlayer` (has played here), `World` |
| Velocity | `Player`, `RegisteredServer` |
| Discord | `User`, `Member`, `Role`, `GuildChannel`, `TextChannel`, `VoiceChannel`, `Message.Attachment` |

They are also methods of `BukkitArgumentTypes`, `VelocityArgumentTypes` and `JdaArgumentTypes`, for instance
`JdaArgumentTypes.channel(ThreadChannel.class, ChannelType.GUILD_PUBLIC_THREAD)`.

A value the type cannot read is refused with the type's message:
`'lots' is not a whole number.`, `100 is too large: the maximum is 64.` ([Messages](messages.md)).

## Optional and greedy

```java
Parameter.required("target", Player.class)
Parameter.optional("amount", int.class, 1)               // 1 when left out
Parameter.optional("reason", String.class)               // absent when left out: context.find(reason)
Parameter.required("message", String.class).asGreedy()  // the rest of the line
Parameter.required("amount", ArgumentTypes.integer(1, 64)).withDescription("How many")
```

The optional parameters come after the required ones, and a greedy one is the last. Too many or too few words
show the usage.

## Suggestions

What the sender types is completed by the parameter's suggestions, or else by its type:

```java
Command.<CommandSender>named("shop")
        .argument("item", String.class)
        .suggests("item", SuggestionProvider.of("apple", "bread"))
```

A `SuggestionProvider` receives the sender and the text typed so far, and returns `Suggestion`s, with an
optional tooltip. The suggestions of a subcommand's name leave out the subcommands the sender cannot use.

## Your own type

```java
public final class WarpType implements ArgumentType<CommandSender, Warp> {

    private final Warps warps;

    public WarpType(Warps warps) {
        this.warps = warps;
    }

    @Override
    public Class<Warp> valueType() {
        return Warp.class;
    }

    @Override
    public ParseResult<Warp> parse(CommandSender sender, String input) {
        return warps.find(input)
                .map(ParseResult::success)
                .orElseGet(() -> ParseResult.failure(WARP_UNKNOWN, input));
    }

    @Override
    public List<Suggestion> suggest(CommandSender sender, String input) {
        return warps.names().stream().map(Suggestion::of).toList();
    }
}

static final MessageKey WARP_UNKNOWN = MessageKey.of("myplugin.warp.unknown");
```

Register it for its class, then any `Warp` parameter uses it:

```java
BukkitCommands.builder(plugin).argumentType(Warp.class, new WarpType(warps)).build();
```

- A failure carries the message the sender reads, with the values to fill it (`{input}`).
- Give the text of `myplugin.warp.unknown` in your [messages](messages.md).
- An exception in `parse` is a bug of the type: it is logged, and the sender reads `argument.invalid`.

## Shapes

`shape()` tells the hosts what an argument looks like, without knowing them:

| Shape | Brigadier (STRICT mode) | Discord |
|---|---|---|
| `word()` (default) | a word | a text option |
| `greedy()` | a greedy string | a text option |
| `integer(min, max)` | a bounded integer (a long past the `int` range) | an integer option with its bounds |
| `decimal(min, max)` | a bounded double | a number option with its bounds |
| `bool()` | a boolean | a boolean option |
| `choice(values)` | a word | a text option with its choices, up to 25; completed as it is typed past that |
| `custom(id)` | a word | a text option, completed as it is typed |

A text option is completed as it is typed when the parameter or its type gives suggestions. The types of the
platforms are native: a Bukkit `Player` is the vanilla player argument on Paper, a Discord `Member` is a user
option.

With a precise shape, the client checks the value before it is sent: a type with bounds should give them in its
shape. The library parses the value again in every case.
