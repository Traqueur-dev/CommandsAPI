package fr.traqueur.commands.brigadier;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.traqueur.commands.command.LabelPolicy;
import fr.traqueur.commands.spi.CommandRegistrar.Registration;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A host running a real Brigadier dispatcher, as Paper and Velocity do: a root label holds one node, an alias is a
 * copy of the node under another name, and the host reports Brigadier's errors to the sender.
 */
final class BrigadierHost implements BrigadierBridge<Sender, Source> {

    private final Map<String, LiteralCommandNode<Source>> roots = new LinkedHashMap<>();
    private final Map<fr.traqueur.commands.argument.ArgumentType<Sender, ?>, NativeArgument<Source>> natives = new HashMap<>();
    private CommandDispatcher<Source> dispatcher = new CommandDispatcher<>();
    private boolean execute;
    /** Keeps the nodes of the unregistered commands, as Paper does until it rebuilds its tree. */
    boolean keepsNodes;
    int refreshes;

    /** Gives an argument type of the library a native Brigadier type, as a host does for its own types. */
    void nativeType(fr.traqueur.commands.argument.ArgumentType<Sender, ?> type, NativeArgument<Source> nativeArgument) {
        natives.put(type, nativeArgument);
    }

    @Override
    public java.util.Optional<NativeArgument<Source>> nativeArgument(fr.traqueur.commands.argument.ArgumentType<Sender, ?> type) {
        return java.util.Optional.ofNullable(natives.get(type));
    }

    @Override
    public Sender sender(Source source) {
        return source.sender();
    }

    @Override
    public Registration register(LiteralCommandNode<Source> node, fr.traqueur.commands.command.CommandNode<Sender> command) {
        Map<String, LiteralCommandNode<Source>> taken = new HashMap<>();
        Map<String, LiteralCommandNode<Source>> mine = new HashMap<>();
        for (String label : command.labels()) {
            LiteralCommandNode<Source> labelled = label.equals(node.getLiteral()) ? node : copy(node, label);
            LiteralCommandNode<Source> holder = roots.get(label);
            if (holder != null && command.labelPolicy() == LabelPolicy.KEEP_EXISTING) {
                continue;
            }
            if (holder != null) {
                taken.put(label, holder);
            }
            roots.put(label, labelled);
            mine.put(label, labelled);
        }
        rebuild();
        return () -> {
            if (keepsNodes) {
                return;
            }
            mine.forEach((label, labelled) -> {
                if (roots.get(label) == labelled) {
                    roots.remove(label);
                    if (taken.containsKey(label)) {
                        roots.put(label, taken.get(label));
                    }
                }
            });
            rebuild();
        };
    }

    @Override
    public void refresh() {
        refreshes++;
    }

    LiteralCommandNode<Source> registerForeign(String label) {
        LiteralCommandNode<Source> node = LiteralArgumentBuilder.<Source>literal(label).executes(context -> 1).build();
        roots.put(label, node);
        rebuild();
        return node;
    }

    /** Adds {@code execute run <command>}, which hands the rest of the line to the root, as vanilla does. */
    void registerExecute() {
        execute = true;
        rebuild();
    }

    boolean runs(String label, CommandNode<Source> node) {
        return roots.get(label) == node;
    }

    boolean has(String label) {
        return roots.containsKey(label);
    }

    LiteralCommandNode<Source> node(String label) {
        return roots.get(label);
    }

    /** Runs a line as the server does: a Brigadier error is sent to the sender, prefixed with {@code brigadier:}. */
    void execute(Sender sender, String line) {
        try {
            dispatcher.execute(line, new Source(sender));
        } catch (CommandSyntaxException e) {
            sender.receive("brigadier: " + e.getRawMessage().getString());
        }
    }

    List<String> suggest(Sender sender, String line) {
        ParseResults<Source> parse = dispatcher.parse(line, new Source(sender));
        return dispatcher.getCompletionSuggestions(parse).join().getList().stream().map(Suggestion::getText).toList();
    }

    private void rebuild() {
        CommandDispatcher<Source> fresh = new CommandDispatcher<>();
        roots.values().forEach(fresh.getRoot()::addChild);
        if (execute) {
            fresh.register(LiteralArgumentBuilder.<Source>literal("execute")
                    .then(LiteralArgumentBuilder.<Source>literal("run").redirect(fresh.getRoot())));
        }
        dispatcher = fresh;
    }

    private static LiteralCommandNode<Source> copy(LiteralCommandNode<Source> node, String label) {
        LiteralCommandNode<Source> copy = new LiteralCommandNode<>(label, node.getCommand(), node.getRequirement(),
                null, null, false);
        node.getChildren().forEach(copy::addChild);
        return copy;
    }
}
