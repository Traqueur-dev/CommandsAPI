package fr.traqueur.commands.internal.registry;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.InvalidCommandException;
import fr.traqueur.commands.command.Parameter;

import java.util.LinkedHashMap;
import java.util.Map;

/** Resolves the argument type of every parameter of a command and its subcommands. */
public final class CommandBinder<S> {

    private final ArgumentTypeRegistry<S> types;

    public CommandBinder(ArgumentTypeRegistry<S> types) {
        this.types = types;
    }

    public BoundCommand<S> bind(CommandNode<S> root) {
        return bind("", root);
    }

    private BoundCommand<S> bind(String parentPath, CommandNode<S> node) {
        String path = parentPath.isEmpty() ? node.name() : parentPath + " " + node.name();
        Map<String, ArgumentType<S, ?>> resolved = new LinkedHashMap<>();
        for (Parameter<?> parameter : node.parameters()) {
            resolved.put(parameter.name(), resolve(path, parameter));
        }
        return new BoundCommand<>(node, resolved, node.children().stream().map(child -> bind(path, child)).toList());
    }

    @SuppressWarnings("unchecked") // the explicit type of a parameter is declared for the sender of its command
    private ArgumentType<S, ?> resolve(String path, Parameter<?> parameter) {
        if (parameter.argumentType().isPresent()) {
            return (ArgumentType<S, ?>) parameter.argumentType().get();
        }
        return types.find(parameter.type()).orElseThrow(() -> new InvalidCommandException(path,
                "no argument type is known for the parameter '" + parameter.name() + "' ("
                        + parameter.type().getName() + "): register one, or give the parameter an argument type"));
    }
}
