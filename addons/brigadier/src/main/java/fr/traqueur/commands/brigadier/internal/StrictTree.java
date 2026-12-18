package fr.traqueur.commands.brigadier.internal;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.traqueur.commands.argument.ArgumentShape;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.brigadier.BrigadierBridge;
import fr.traqueur.commands.brigadier.NativeArgument;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.Dispatcher;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * The tree of {@link fr.traqueur.commands.brigadier.MessageMode#STRICT}: a literal per command and subcommand,
 * hidden from the senders who cannot use it, and a typed node per parameter. A node is executable once every
 * required parameter is given. Running it hands the values to the library by name: the text the sender typed, or
 * the value the host resolved for a native argument.
 *
 * @param <S> the type of the sender
 * @param <C> the type of the Brigadier source
 */
final class StrictTree<S, C> {

    private final BrigadierBridge<S, C> bridge;
    private final ArgumentTypeRegistry<S> types;
    private final Dispatcher<S> dispatcher;

    StrictTree(BrigadierBridge<S, C> bridge, ArgumentTypeRegistry<S> types, Dispatcher<S> dispatcher) {
        this.bridge = bridge;
        this.types = types;
        this.dispatcher = dispatcher;
    }

    LiteralCommandNode<C> build(CommandNode<S> root, BooleanSupplier held) {
        LiteralArgumentBuilder<C> literal = literal(root.name(), root, List.of(root.name()));
        Predicate<C> visible = literal.getRequirement();
        return literal.requires(source -> held.getAsBoolean() && visible.test(source)).build();
    }

    private LiteralArgumentBuilder<C> literal(String label, CommandNode<S> node, List<String> path) {
        LiteralArgumentBuilder<C> literal = LiteralArgumentBuilder.<C>literal(label)
                .requires(source -> dispatcher.isVisible(bridge.sender(source), path));
        if (node.isExecutable()) {
            parameters(literal, node, path);
        }
        for (CommandNode<S> child : node.children()) {
            List<String> childPath = new ArrayList<>(path);
            childPath.add(child.name());
            for (String childLabel : child.labels()) {
                literal.then(literal(childLabel, child, List.copyOf(childPath)));
            }
        }
        return literal;
    }

    /** Chains the parameters, from the last one, so that each node knows whether the rest may be left out. */
    private void parameters(LiteralArgumentBuilder<C> literal, CommandNode<S> node, List<String> path) {
        List<Parameter<?>> parameters = node.parameters();
        Map<String, NativeArgument<C>> natives = new HashMap<>();
        ArgumentBuilder<C, ?> next = null;
        for (int i = parameters.size() - 1; i >= 0; i--) {
            Parameter<?> parameter = parameters.get(i);
            fr.traqueur.commands.argument.ArgumentType<S, ?> type = typeOf(parameter);
            Optional<NativeArgument<C>> nativeArgument = bridge.nativeArgument(type);
            nativeArgument.ifPresent(found -> natives.put(parameter.name(), found));
            RequiredArgumentBuilder<C, ?> argument = RequiredArgumentBuilder.argument(parameter.name(),
                    nativeArgument.<ArgumentType<?>>map(NativeArgument::type).orElseGet(() -> brigadierType(parameter, type)));
            if (nativeArgument.isEmpty() || node.suggestions(parameter.name()).isPresent()) {
                argument.suggests((context, builder) -> Suggestions.fill(builder, dispatcher.suggest(
                        bridge.sender(context.getSource()), path, parameter.name(), builder.getRemaining())).buildFuture());
            }
            if (restIsOptional(parameters, i + 1)) {
                List<Parameter<?>> given = parameters.subList(0, i + 1);
                argument.executes(context -> run(context, path, given, natives));
            }
            if (next != null) {
                argument.then(next);
            }
            next = argument;
        }
        if (restIsOptional(parameters, 0)) {
            literal.executes(context -> run(context, path, List.of(), natives));
        }
        if (next != null) {
            literal.then(next);
        }
    }

    private int run(CommandContext<C> context, List<String> path, List<Parameter<?>> given,
                    Map<String, NativeArgument<C>> natives) throws CommandSyntaxException {
        Map<String, Object> values = new HashMap<>();
        for (Parameter<?> parameter : given) {
            NativeArgument<C> nativeArgument = natives.get(parameter.name());
            values.put(parameter.name(), nativeArgument != null
                    ? nativeArgument.resolver().resolve(context, parameter.name())
                    : typed(context, parameter.name()));
        }
        S sender = bridge.sender(context.getSource());
        return dispatcher.dispatch(sender, CommandInput.named(path, values)).isSuccess() ? 1 : 0;
    }

    /** The text the sender typed for an argument: the library parses it, with its own type. */
    private static String typed(CommandContext<?> context, String name) {
        for (ParsedCommandNode<?> parsed : context.getNodes()) {
            if (parsed.getNode() instanceof ArgumentCommandNode<?, ?> argument && argument.getName().equals(name)) {
                return parsed.getRange().get(context.getInput());
            }
        }
        throw new IllegalStateException("The argument '" + name + "' was not parsed");
    }

    @SuppressWarnings("unchecked")
    private fr.traqueur.commands.argument.ArgumentType<S, ?> typeOf(Parameter<?> parameter) {
        Optional<? extends fr.traqueur.commands.argument.ArgumentType<?, ?>> explicit = parameter.argumentType();
        if (explicit.isPresent()) {
            return (fr.traqueur.commands.argument.ArgumentType<S, ?>) explicit.get();
        }
        Optional<? extends fr.traqueur.commands.argument.ArgumentType<S, ?>> registered = types.find(parameter.type());
        return registered.orElseThrow(() -> new IllegalStateException("No argument type for '" + parameter.name() + "'"));
    }

    private static ArgumentType<?> brigadierType(Parameter<?> parameter, fr.traqueur.commands.argument.ArgumentType<?, ?> type) {
        if (parameter.isGreedy()) {
            return StringArgumentType.greedyString();
        }
        return switch (type.shape()) {
            case ArgumentShape.Greedy greedy -> StringArgumentType.greedyString();
            case ArgumentShape.Bool bool -> BoolArgumentType.bool();
            case ArgumentShape.IntegerRange range when range.min() >= Integer.MIN_VALUE && range.max() <= Integer.MAX_VALUE ->
                    IntegerArgumentType.integer((int) range.min(), (int) range.max());
            case ArgumentShape.IntegerRange range -> LongArgumentType.longArg(range.min(), range.max());
            case ArgumentShape.DecimalRange range -> DoubleArgumentType.doubleArg(finite(range.min()), finite(range.max()));
            case ArgumentShape.Word word -> StringArgumentType.word();
            case ArgumentShape.Choice choice -> StringArgumentType.word();
            case ArgumentShape.Custom custom -> StringArgumentType.word();
        };
    }

    private static double finite(double value) {
        return Math.max(-Double.MAX_VALUE, Math.min(Double.MAX_VALUE, value));
    }

    private static boolean restIsOptional(List<Parameter<?>> parameters, int from) {
        return parameters.subList(from, parameters.size()).stream().allMatch(Parameter::isOptional);
    }
}
