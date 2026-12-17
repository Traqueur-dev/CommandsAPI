package fr.traqueur.commands.description;

import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.Parameter;

import java.util.List;
import java.util.StringJoiner;

/**
 * Writes how to use a command, such as {@code /give <target> [amount]} or {@code /home <set|delete>}.
 * <p>
 * Required parameters are written {@code <name>}, optional ones {@code [name]}, a greedy one {@code <name...>}.
 * Subcommands are listed {@code <a|b>} when the command does nothing itself, {@code [a|b]} otherwise. A usage
 * written on the command replaces the generated one.
 * </p>
 */
public final class UsageFormatter {

    private UsageFormatter() {
    }

    /**
     * Writes the usage of a command.
     *
     * @param path    the labels from the root to the command, as the sender typed them
     * @param command the command
     * @return the usage
     */
    public static String usage(List<String> path, CommandNode<?> command) {
        if (command.usage().isPresent()) {
            return command.usage().get();
        }
        StringJoiner usage = new StringJoiner(" ", "/", "");
        path.forEach(usage::add);
        if (command.isExecutable()) {
            command.parameters().forEach(parameter -> usage.add(format(parameter)));
        }
        if (!command.children().isEmpty() && (!command.isExecutable() || command.parameters().isEmpty())) {
            String children = String.join("|", command.children().stream().map(CommandNode::name).toList());
            usage.add(command.isExecutable() ? "[" + children + "]" : "<" + children + ">");
        }
        return usage.toString();
    }

    /**
     * Writes one parameter: {@code <name>}, {@code [name]} or {@code <name...>}.
     *
     * @param parameter the parameter
     * @return the parameter as it appears in a usage
     */
    public static String format(Parameter<?> parameter) {
        String name = parameter.name() + (parameter.isGreedy() ? "..." : "");
        return parameter.isOptional() ? "[" + name + "]" : "<" + name + ">";
    }
}
