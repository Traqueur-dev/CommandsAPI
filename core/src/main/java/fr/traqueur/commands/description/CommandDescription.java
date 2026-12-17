package fr.traqueur.commands.description;

import fr.traqueur.commands.command.CommandNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A registered command as plain data, to write the documentation or the help of a plugin.
 *
 * @param name        the name
 * @param path        the labels from the root, such as {@code "shop give"}
 * @param aliases     the other names
 * @param description the description, empty if there is none
 * @param usage       how to use the command
 * @param permission  the permission, or empty if anyone may run it
 * @param parameters  the parameters, in order
 * @param children    the subcommands
 */
public record CommandDescription(String name, String path, List<String> aliases, String description, String usage,
                                 Optional<String> permission, List<ParameterDescription> parameters,
                                 List<CommandDescription> children) {

    /**
     * Creates a description.
     *
     * @param name        the name
     * @param path        the labels from the root
     * @param aliases     the other names
     * @param description the description
     * @param usage       how to use the command
     * @param permission  the permission
     * @param parameters  the parameters
     * @param children    the subcommands
     */
    public CommandDescription {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(path, "path");
        aliases = List.copyOf(aliases);
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(usage, "usage");
        Objects.requireNonNull(permission, "permission");
        parameters = List.copyOf(parameters);
        children = List.copyOf(children);
    }

    /**
     * Describes a root command and its subcommands.
     *
     * @param root the root command
     * @return the description
     */
    public static CommandDescription of(CommandNode<?> root) {
        return of(List.of(), root);
    }

    private static CommandDescription of(List<String> parentPath, CommandNode<?> command) {
        List<String> path = new ArrayList<>(parentPath);
        path.add(command.name());
        return new CommandDescription(command.name(), String.join(" ", path), command.aliases(),
                command.description(), UsageFormatter.usage(path, command), command.permission(),
                command.parameters().stream().map(ParameterDescription::of).toList(),
                command.children().stream().map(child -> of(path, child)).toList());
    }
}
