package fr.traqueur.commands.velocity;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.Command;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.RawCommand;
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The proxy's command manager, in memory, with the behaviour of Velocity's: the labels ignore case, a label
 * registered again replaces its command, unregistering a meta removes the labels it still holds, and the
 * arguments reach a raw command as the rest of the line.
 */
final class ProxyCommands implements CommandManager {

    private record Registered(CommandMeta meta, Command command) {
    }

    private final Map<String, Registered> labels = new ConcurrentHashMap<>();
    private CommandDispatcher<CommandSource> brigadier = new CommandDispatcher<>();

    @Override
    public CommandMeta.Builder metaBuilder(String alias) {
        List<String> aliases = new ArrayList<>(List.of(alias.toLowerCase(Locale.ROOT)));
        Object[] plugin = new Object[1];
        return new CommandMeta.Builder() {
            @Override
            public CommandMeta.Builder aliases(String... more) {
                for (String other : more) {
                    aliases.add(other.toLowerCase(Locale.ROOT));
                }
                return this;
            }

            @Override
            public CommandMeta.Builder hint(CommandNode<CommandSource> node) {
                return this;
            }

            @Override
            public CommandMeta.Builder plugin(Object owner) {
                plugin[0] = owner;
                return this;
            }

            @Override
            public CommandMeta build() {
                List<String> built = List.copyOf(aliases);
                Object owner = plugin[0];
                return new CommandMeta() {
                    @Override
                    public Collection<String> getAliases() {
                        return built;
                    }

                    @Override
                    public Collection<CommandNode<CommandSource>> getHints() {
                        return List.of();
                    }

                    @Override
                    public Object getPlugin() {
                        return owner;
                    }
                };
            }
        };
    }

    @Override
    public void register(CommandMeta meta, Command command) {
        if (command instanceof BrigadierCommand brigadierCommand && meta.getAliases().stream()
                .anyMatch(alias -> !alias.equals(brigadierCommand.getNode().getLiteral()))) {
            throw new IllegalArgumentException("The bridge registers each label with a node of that name");
        }
        meta.getAliases().forEach(alias -> labels.put(alias, new Registered(meta, command)));
        rebuild();
    }

    @Override
    public void unregister(String alias) {
        labels.remove(alias.toLowerCase(Locale.ROOT));
        rebuild();
    }

    @Override
    public void unregister(CommandMeta meta) {
        labels.values().removeIf(registered -> registered.meta() == meta);
        rebuild();
    }

    /** The proxy's Brigadier tree: the nodes of the Brigadier commands. */
    private void rebuild() {
        CommandDispatcher<CommandSource> fresh = new CommandDispatcher<>();
        labels.values().forEach(registered -> {
            if (registered.command() instanceof BrigadierCommand command) {
                fresh.getRoot().addChild(command.getNode());
            }
        });
        brigadier = fresh;
    }

    Command command(String alias) {
        Registered registered = labels.get(alias);
        return registered == null ? null : registered.command();
    }

    LiteralCommandNode<CommandSource> node(String alias) {
        Registered registered = labels.get(alias);
        return registered != null && registered.command() instanceof BrigadierCommand command ? command.getNode() : null;
    }

    @Override
    public CommandMeta getCommandMeta(String alias) {
        Registered registered = labels.get(alias.toLowerCase(Locale.ROOT));
        return registered == null ? null : registered.meta();
    }

    @Override
    public CompletableFuture<Boolean> executeAsync(CommandSource source, String line) {
        return CompletableFuture.completedFuture(execute(source, line));
    }

    @Override
    public CompletableFuture<Boolean> executeImmediatelyAsync(CommandSource source, String line) {
        return executeAsync(source, line);
    }

    @Override
    public CompletableFuture<List<String>> offerSuggestions(CommandSource source, String line) {
        int space = line.indexOf(' ');
        if (space < 0) {
            return CompletableFuture.completedFuture(labels.keySet().stream()
                    .filter(label -> label.startsWith(line.toLowerCase(Locale.ROOT))).sorted().toList());
        }
        Registered registered = labels.get(line.substring(0, space).toLowerCase(Locale.ROOT));
        if (registered != null && registered.command() instanceof BrigadierCommand) {
            return CompletableFuture.completedFuture(brigadier.getCompletionSuggestions(brigadier.parse(line, source))
                    .join().getList().stream().map(Suggestion::getText).toList());
        }
        if (registered == null || !(registered.command() instanceof RawCommand raw)) {
            return CompletableFuture.completedFuture(List.of());
        }
        return CompletableFuture.completedFuture(raw.suggest(invocation(source, line.substring(0, space),
                line.substring(space + 1))));
    }

    @Override
    public CompletableFuture<Suggestions> offerBrigadierSuggestions(CommandSource source, String line) {
        throw new UnsupportedOperationException("Brigadier suggestions are not used by the platform");
    }

    @Override
    @SuppressWarnings("deprecation")
    public void register(BrigadierCommand command) {
        throw new UnsupportedOperationException("The bridge registers each label with its own meta");
    }

    @Override
    public CommandMeta.Builder metaBuilder(BrigadierCommand command) {
        throw new UnsupportedOperationException("The bridge builds its metas from the labels");
    }

    @Override
    public Collection<String> getAliases() {
        return Set.copyOf(labels.keySet());
    }

    @Override
    public boolean hasCommand(String alias) {
        return labels.containsKey(alias.toLowerCase(Locale.ROOT));
    }

    @Override
    public boolean hasCommand(String alias, CommandSource source) {
        return hasCommand(alias);
    }

    /** Whether the label runs this command. */
    boolean runs(String alias, Command command) {
        Registered registered = labels.get(alias.toLowerCase(Locale.ROOT));
        return registered != null && registered.command() == command;
    }

    private boolean execute(CommandSource source, String line) {
        int space = line.indexOf(' ');
        String alias = space < 0 ? line : line.substring(0, space);
        Registered registered = labels.get(alias.toLowerCase(Locale.ROOT));
        if (registered != null && registered.command() instanceof BrigadierCommand) {
            // Velocity answers a Brigadier error with its message
            try {
                brigadier.execute(line, source);
            } catch (CommandSyntaxException e) {
                source.sendMessage(Component.text("brigadier: " + e.getRawMessage().getString()));
            }
            return true;
        }
        if (registered == null || !(registered.command() instanceof RawCommand raw)) {
            return false;
        }
        RawCommand.Invocation invocation = invocation(source, alias, space < 0 ? "" : line.substring(space + 1));
        if (!raw.hasPermission(invocation)) {
            return false;
        }
        raw.execute(invocation);
        return true;
    }

    private static RawCommand.Invocation invocation(CommandSource source, String alias, String arguments) {
        return new RawCommand.Invocation() {
            @Override
            public String alias() {
                return alias;
            }

            @Override
            public CommandSource source() {
                return source;
            }

            @Override
            public String arguments() {
                return arguments;
            }
        };
    }
}
