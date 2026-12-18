package fr.traqueur.commands.command;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.metadata.Metadata;
import fr.traqueur.commands.metadata.MetadataKey;
import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.suggestion.SuggestionProvider;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Builds a {@link CommandNode}, and checks at {@link #build()} that the command can work.
 * <p>
 * A builder is not thread-safe. It can build several nodes: each call to {@link #build()} returns a new,
 * independent node.
 * </p>
 *
 * @param <S> the type of the sender
 */
public final class CommandBuilder<S> {

    private final String name;
    private final List<String> aliases = new ArrayList<>();
    private String description = "";
    private String usage;
    private String permission;
    private final List<Requirement<S>> requirements = new ArrayList<>();
    private Class<? extends S> senderType;
    private final List<Parameter<?>> parameters = new ArrayList<>();
    private final Map<String, SuggestionProvider<S>> suggestions = new LinkedHashMap<>();
    private CommandExecutor<S> executor;
    private final List<Function<String, CommandNode<S>>> children = new ArrayList<>();
    private boolean async;
    private LabelPolicy labelPolicy = LabelPolicy.KEEP_EXISTING;
    private Metadata metadata = Metadata.empty();

    CommandBuilder(String name) {
        this.name = Names.check(name, "command name");
    }

    /**
     * Adds other names for the command.
     *
     * @param aliases the aliases, one word each
     * @return this builder
     */
    public CommandBuilder<S> aliases(String... aliases) {
        for (String alias : aliases) {
            this.aliases.add(Names.check(alias, "alias"));
        }
        return this;
    }

    /**
     * Sets the description of the command.
     *
     * @param description the description
     * @return this builder
     */
    public CommandBuilder<S> description(String description) {
        this.description = Objects.requireNonNull(description, "description");
        return this;
    }

    /**
     * Sets the usage shown to the sender, in place of the one generated from the parameters.
     *
     * @param usage the usage
     * @return this builder
     */
    public CommandBuilder<S> usage(String usage) {
        this.usage = Objects.requireNonNull(usage, "usage");
        return this;
    }

    /**
     * Sets the permission needed to run the command.
     *
     * @param permission the permission
     * @return this builder
     */
    public CommandBuilder<S> permission(String permission) {
        this.permission = Names.check(permission, "permission");
        return this;
    }

    /**
     * Adds a requirement the sender must meet, checked after the permission and the previous requirements.
     *
     * @param requirement the requirement
     * @return this builder
     */
    public CommandBuilder<S> requires(Requirement<S> requirement) {
        this.requirements.add(Objects.requireNonNull(requirement, "requirement"));
        return this;
    }

    /**
     * Restricts the command to a type of sender, such as players.
     *
     * @param senderType the type the sender must have
     * @return this builder
     */
    public CommandBuilder<S> senderType(Class<? extends S> senderType) {
        this.senderType = Objects.requireNonNull(senderType, "senderType");
        return this;
    }

    /**
     * Adds a parameter.
     *
     * @param parameter the parameter
     * @return this builder
     */
    public CommandBuilder<S> argument(Parameter<?> parameter) {
        this.parameters.add(Objects.requireNonNull(parameter, "parameter"));
        return this;
    }

    /**
     * Adds a required parameter parsed with the type the registry knows for its class.
     *
     * @param name the name of the parameter
     * @param type the class of the value
     * @return this builder
     */
    public CommandBuilder<S> argument(String name, Class<?> type) {
        return argument(Parameter.required(name, type));
    }

    /**
     * Adds a required parameter parsed with an argument type.
     *
     * @param name         the name of the parameter
     * @param argumentType the argument type
     * @return this builder
     */
    public CommandBuilder<S> argument(String name, ArgumentType<S, ?> argumentType) {
        return argument(Parameter.required(name, argumentType));
    }

    /**
     * Gives the suggestions of a parameter, in place of those of its argument type.
     *
     * @param parameter the name of the parameter
     * @param provider  the suggestions
     * @return this builder
     */
    public CommandBuilder<S> suggests(String parameter, SuggestionProvider<S> provider) {
        this.suggestions.put(Objects.requireNonNull(parameter, "parameter"), Objects.requireNonNull(provider, "provider"));
        return this;
    }

    /**
     * Sets what the command does.
     *
     * @param executor the executor
     * @return this builder
     */
    public CommandBuilder<S> executes(CommandExecutor<S> executor) {
        this.executor = Objects.requireNonNull(executor, "executor");
        return this;
    }

    /**
     * Adds a subcommand, built with the parent.
     *
     * @param child the builder of the subcommand
     * @return this builder
     */
    public CommandBuilder<S> subcommand(CommandBuilder<S> child) {
        Objects.requireNonNull(child, "child");
        this.children.add(child::build);
        return this;
    }

    /**
     * Adds a subcommand already built.
     *
     * @param child the subcommand
     * @return this builder
     */
    public CommandBuilder<S> subcommand(CommandNode<S> child) {
        Objects.requireNonNull(child, "child");
        this.children.add(path -> child);
        return this;
    }

    /**
     * Adds a subcommand written as a class, built with the parent.
     *
     * @param child the subcommand
     * @return this builder
     */
    public CommandBuilder<S> subcommand(CommandDefinition<S> child) {
        Objects.requireNonNull(child, "child");
        this.children.add(child::toNode);
        return this;
    }

    /**
     * Runs the command on the platform's pool instead of the thread of the call.
     *
     * @return this builder
     */
    public CommandBuilder<S> async() {
        this.async = true;
        return this;
    }

    /**
     * Takes the label of the command even if another plugin or the host already uses it; the library gives
     * it back when the command is unregistered. Only meaningful on a root command.
     *
     * @return this builder
     */
    public CommandBuilder<S> takeOverLabel() {
        this.labelPolicy = LabelPolicy.TAKE_OVER;
        return this;
    }

    /**
     * Attaches a metadata value to the command.
     *
     * @param key   the key
     * @param value the value
     * @param <V>   the type of the value
     * @return this builder
     */
    public <V> CommandBuilder<S> metadata(MetadataKey<V> key, V value) {
        this.metadata = metadata.with(key, value);
        return this;
    }

    /**
     * Builds the command and its subcommands.
     *
     * @return the command
     * @throws InvalidCommandException if the command cannot work: it has neither an executor nor subcommands,
     *                                 a required parameter follows an optional one, a greedy parameter is not
     *                                 the last one, two parameters or two subcommands have the same name, or
     *                                 suggestions name a parameter that does not exist
     */
    public CommandNode<S> build() {
        return build("");
    }

    CommandNode<S> build(String parentPath) {
        String path = parentPath.isEmpty() ? name : parentPath + " " + name;
        checkAliases(path);
        checkParameters(path);
        List<CommandNode<S>> nodes = children.stream().map(child -> child.apply(path)).toList();
        checkChildren(path, nodes);
        if (executor == null && nodes.isEmpty()) {
            throw new InvalidCommandException(path, "it has neither an executor nor subcommands");
        }
        return new CommandNode<>(name, aliases, description, usage, permission, requirements, senderType,
                parameters, suggestions, executor, nodes, async, labelPolicy, metadata);
    }

    private void checkAliases(String path) {
        Set<String> labels = new HashSet<>();
        labels.add(name.toLowerCase(Locale.ROOT));
        for (String alias : aliases) {
            if (!labels.add(alias.toLowerCase(Locale.ROOT))) {
                throw new InvalidCommandException(path, "the label '" + alias + "' is given twice");
            }
        }
    }

    private void checkParameters(String path) {
        Set<String> names = new HashSet<>();
        Parameter<?> optional = null;
        for (int i = 0; i < parameters.size(); i++) {
            Parameter<?> parameter = parameters.get(i);
            if (!names.add(parameter.name())) {
                throw new InvalidCommandException(path, "two parameters are named '" + parameter.name() + "'");
            }
            if (parameter.isOptional()) {
                optional = parameter;
            } else if (optional != null) {
                throw new InvalidCommandException(path, "the required parameter '" + parameter.name()
                        + "' follows the optional parameter '" + optional.name() + "'");
            }
            if (parameter.isGreedy() && i != parameters.size() - 1) {
                throw new InvalidCommandException(path, "the greedy parameter '" + parameter.name()
                        + "' must be the last one");
            }
        }
        for (String parameter : suggestions.keySet()) {
            if (!names.contains(parameter)) {
                throw new InvalidCommandException(path, "suggestions are given for '" + parameter
                        + "', which is not a parameter");
            }
        }
    }

    private static <S> void checkChildren(String path, List<CommandNode<S>> children) {
        Map<String, String> owners = new LinkedHashMap<>();
        for (CommandNode<S> child : children) {
            for (String label : child.labels()) {
                String previous = owners.putIfAbsent(label.toLowerCase(Locale.ROOT), child.name());
                if (previous != null) {
                    throw new InvalidCommandException(path, "the subcommands '" + previous + "' and '"
                            + child.name() + "' both use the label '" + label + "'");
                }
            }
        }
    }
}
