package fr.traqueur.commands.internal.registry;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.Parameter;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A command with the argument type of each of its parameters, resolved once when it is registered.
 */
public record BoundCommand<S>(CommandNode<S> node, Map<String, ArgumentType<S, ?>> types,
                              List<BoundCommand<S>> children) {

    public BoundCommand {
        types = Map.copyOf(types);
        children = List.copyOf(children);
    }

    public ArgumentType<S, ?> type(Parameter<?> parameter) {
        return types.get(parameter.name());
    }

    public Optional<BoundCommand<S>> child(String label) {
        return children.stream().filter(child -> child.node().isNamed(label)).findFirst();
    }
}
