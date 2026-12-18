package fr.traqueur.commands.brigadier.internal;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.traqueur.commands.brigadier.BrigadierBridge;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.Dispatcher;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/**
 * The tree of {@link fr.traqueur.commands.brigadier.MessageMode#LIBRARY}: the literal of the command, then the
 * rest of the line as one greedy argument. Both run the line through the library, which routes, parses and
 * answers as on a command map, and the argument asks the library for its suggestions, which leave out what the
 * sender cannot use.
 * <p>
 * The subcommands are not literals: Brigadier gives a literal it finds in the line to that literal alone, so a
 * subcommand hidden from the sender would make the line fail with Brigadier's message instead of the library's.
 *
 * @param <S> the type of the sender
 * @param <C> the type of the Brigadier source
 */
final class LibraryTree<S, C> {

    static final String ARGUMENTS = "arguments";

    private final BrigadierBridge<S, C> bridge;
    private final Dispatcher<S> dispatcher;

    LibraryTree(BrigadierBridge<S, C> bridge, Dispatcher<S> dispatcher) {
        this.bridge = bridge;
        this.dispatcher = dispatcher;
    }

    LiteralCommandNode<C> build(CommandNode<S> root, BooleanSupplier held) {
        return LiteralArgumentBuilder.<C>literal(root.name())
                .requires(source -> held.getAsBoolean())
                .executes(this::run)
                .then(RequiredArgumentBuilder.<C, String>argument(ARGUMENTS, StringArgumentType.greedyString())
                        .suggests(this::suggest)
                        .executes(this::run))
                .build();
    }

    private int run(CommandContext<C> context) {
        String line = context.getInput().substring(start(context));
        List<String> tokens = Arrays.stream(line.split(" ")).filter(token -> !token.isEmpty()).toList();
        CommandInput input = CommandInput.tokens(label(tokens.getFirst()), tokens.subList(1, tokens.size()));
        return dispatcher.dispatch(bridge.sender(context.getSource()), input).isSuccess() ? 1 : 0;
    }

    private java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggest(
            CommandContext<C> context, SuggestionsBuilder builder) {
        int start = start(context);
        String line = builder.getInput().substring(start);
        List<String> tokens = Arrays.asList(line.split(" ", -1));
        CommandInput.Tokens input = new CommandInput.Tokens(label(tokens.getFirst()), tokens.subList(1, tokens.size()));
        SuggestionsBuilder last = builder.createOffset(start + line.lastIndexOf(' ') + 1);
        return Suggestions.fill(last, dispatcher.suggest(bridge.sender(context.getSource()), input)).buildFuture();
    }

    /** Where the command starts in the input: after {@code execute … run}, the input holds more than the command. */
    private static int start(CommandContext<?> context) {
        return context.getNodes().isEmpty() ? context.getRange().getStart()
                : context.getNodes().getFirst().getRange().getStart();
    }

    /** The label without the namespace a host may add, such as {@code plugin:spawn}. */
    private static String label(String token) {
        return token.substring(token.indexOf(':') + 1).toLowerCase(Locale.ROOT);
    }
}
