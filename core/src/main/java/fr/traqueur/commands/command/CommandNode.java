package fr.traqueur.commands.command;

import fr.traqueur.commands.metadata.Metadata;
import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.suggestion.SuggestionProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A command, with its subcommands: an immutable description built by {@link CommandBuilder}.
 * <p>
 * The builder, the {@link CommandDefinition class style} and the annotations addon all produce a node. A
 * node never changes once built: to change a registered command, build a new node and replace the old one.
 * </p>
 *
 * @param <S> the type of the sender
 */
public final class CommandNode<S> {

    private final String name;
    private final List<String> aliases;
    private final String description;
    private final String usage;
    private final String permission;
    private final List<Requirement<S>> requirements;
    private final Class<? extends S> senderType;
    private final List<Parameter<?>> parameters;
    private final Map<String, SuggestionProvider<S>> suggestions;
    private final CommandExecutor<S> executor;
    private final List<CommandNode<S>> children;
    private final boolean async;
    private final LabelPolicy labelPolicy;
    private final Metadata metadata;

    CommandNode(String name, List<String> aliases, String description, String usage, String permission,
                List<Requirement<S>> requirements, Class<? extends S> senderType, List<Parameter<?>> parameters,
                Map<String, SuggestionProvider<S>> suggestions, CommandExecutor<S> executor,
                List<CommandNode<S>> children, boolean async, LabelPolicy labelPolicy, Metadata metadata) {
        this.name = name;
        this.aliases = List.copyOf(aliases);
        this.description = description;
        this.usage = usage;
        this.permission = permission;
        this.requirements = List.copyOf(requirements);
        this.senderType = senderType;
        this.parameters = List.copyOf(parameters);
        this.suggestions = Map.copyOf(suggestions);
        this.executor = executor;
        this.children = List.copyOf(children);
        this.async = async;
        this.labelPolicy = labelPolicy;
        this.metadata = metadata;
    }

    /**
     * Returns the name of the command.
     *
     * @return the name
     */
    public String name() {
        return name;
    }

    /**
     * Returns the other names of the command.
     *
     * @return the aliases, possibly empty
     */
    public List<String> aliases() {
        return aliases;
    }

    /**
     * Returns the name and the aliases of the command.
     *
     * @return the name first, then the aliases
     */
    public List<String> labels() {
        List<String> labels = new ArrayList<>(aliases.size() + 1);
        labels.add(name);
        labels.addAll(aliases);
        return List.copyOf(labels);
    }

    /**
     * Tells whether a label is the name or an alias of this command, ignoring case.
     *
     * @param label the label
     * @return {@code true} if the label names this command
     */
    public boolean isNamed(String label) {
        return name.equalsIgnoreCase(label) || aliases.stream().anyMatch(alias -> alias.equalsIgnoreCase(label));
    }

    /**
     * Returns the description of the command.
     *
     * @return the description, empty if there is none
     */
    public String description() {
        return description;
    }

    /**
     * Returns the usage written for the command, in place of the one generated from its parameters.
     *
     * @return the usage, or empty to generate it
     */
    public Optional<String> usage() {
        return Optional.ofNullable(usage);
    }

    /**
     * Returns the permission needed to run the command.
     *
     * @return the permission, or empty if anyone may run it
     */
    public Optional<String> permission() {
        return Optional.ofNullable(permission);
    }

    /**
     * Returns the requirements the sender must meet, checked in this order after the permission.
     *
     * @return the requirements
     */
    public List<Requirement<S>> requirements() {
        return requirements;
    }

    /**
     * Returns the type the sender must have, such as players only.
     *
     * @return the type of sender, or empty if any sender may run the command
     */
    public Optional<Class<? extends S>> senderType() {
        return Optional.ofNullable(senderType);
    }

    /**
     * Returns the parameters, in the order the sender gives them.
     *
     * @return the parameters
     */
    public List<Parameter<?>> parameters() {
        return parameters;
    }

    /**
     * Returns a parameter by name.
     *
     * @param name the name of the parameter
     * @return the parameter, or empty if the command has none of this name
     */
    public Optional<Parameter<?>> parameter(String name) {
        return parameters.stream().filter(parameter -> parameter.name().equals(name)).findFirst();
    }

    /**
     * Returns the suggestions given for a parameter in place of those of its argument type.
     *
     * @param parameter the name of the parameter
     * @return the suggestion provider, or empty to use the argument type
     */
    public Optional<SuggestionProvider<S>> suggestions(String parameter) {
        return Optional.ofNullable(suggestions.get(parameter));
    }

    /**
     * Returns what the command does.
     *
     * @return the executor, or empty for a command that only groups subcommands
     */
    public Optional<CommandExecutor<S>> executor() {
        return Optional.ofNullable(executor);
    }

    /**
     * Tells whether the command does something itself, besides its subcommands.
     *
     * @return {@code true} if the command has an executor
     */
    public boolean isExecutable() {
        return executor != null;
    }

    /**
     * Returns the subcommands.
     *
     * @return the subcommands, possibly empty
     */
    public List<CommandNode<S>> children() {
        return children;
    }

    /**
     * Returns a subcommand by name or alias, ignoring case.
     *
     * @param label the name or an alias of the subcommand
     * @return the subcommand, or empty if there is none of this label
     */
    public Optional<CommandNode<S>> child(String label) {
        return children.stream().filter(child -> child.isNamed(label)).findFirst();
    }

    /**
     * Tells whether the command runs on the platform's pool instead of the thread of the call.
     *
     * @return {@code true} for an asynchronous command
     */
    public boolean isAsync() {
        return async;
    }

    /**
     * Returns what happens when the label of this command is already used.
     *
     * @return the label policy
     */
    public LabelPolicy labelPolicy() {
        return labelPolicy;
    }

    /**
     * Returns the metadata of the command.
     *
     * @return the metadata
     */
    public Metadata metadata() {
        return metadata;
    }

    @Override
    public String toString() {
        return "CommandNode[" + name + (parameters.isEmpty() ? "" : " " + parameters)
                + (children.isEmpty() ? "" : ", children=" + children.stream().map(CommandNode::name).toList()) + "]";
    }
}
