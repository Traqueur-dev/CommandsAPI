package fr.traqueur.commands.command;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.metadata.MetadataKey;
import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.suggestion.SuggestionProvider;

/**
 * The class style: a command written as a class, whose parameters are fields.
 *
 * <pre>{@code
 * final class GiveCommand extends CommandDefinition<CommandSender> {
 *     private final Parameter<Player> target = required("target", Player.class);
 *     private final Parameter<Integer> amount = optional("amount", ArgumentTypes.integer(1, 64), 1);
 *
 *     GiveCommand() {
 *         super("give");
 *         permission("shop.give");
 *         subcommand(new GiveAllCommand());
 *     }
 *
 *     @Override
 *     protected void execute(CommandContext<CommandSender> ctx) {
 *         ctx.get(target).getInventory().addItem(new ItemStack(Material.DIAMOND, ctx.get(amount)));
 *     }
 * }
 * }</pre>
 * <p>
 * Parameters are declared in the order the sender gives them, as fields or in the constructor. A command that
 * only groups subcommands does not override {@link #execute(CommandContext)}. {@link #toNode()} builds the
 * same {@link CommandNode} as the builder would, with the same checks.
 * </p>
 *
 * @param <S> the type of the sender
 */
public abstract class CommandDefinition<S> {

    private final CommandBuilder<S> builder;

    /**
     * Creates the command.
     *
     * @param name the name of the command, one word
     * @throws IllegalArgumentException if the name is empty or contains a space
     */
    protected CommandDefinition(String name) {
        this.builder = new CommandBuilder<>(name);
    }

    /**
     * Runs the command. Override it unless the command only groups subcommands.
     *
     * @param context the sender, the command and the parsed arguments
     * @throws Exception if the command fails
     */
    protected void execute(CommandContext<S> context) throws Exception {
        throw new UnsupportedOperationException(getClass().getName() + " does not override execute");
    }

    /**
     * Builds the command and its subcommands.
     *
     * @return the command
     * @throws InvalidCommandException if the command cannot work
     */
    public final CommandNode<S> toNode() {
        return toNode("");
    }

    final CommandNode<S> toNode(String parentPath) {
        if (overridesExecute()) {
            builder.executes(this::execute);
        }
        return builder.build(parentPath);
    }

    private boolean overridesExecute() {
        for (Class<?> type = getClass(); type != CommandDefinition.class; type = type.getSuperclass()) {
            try {
                type.getDeclaredMethod("execute", CommandContext.class);
                return true;
            } catch (NoSuchMethodException e) {
                // look in the superclass
            }
        }
        return false;
    }

    /**
     * Declares a parameter the sender must give, parsed with the type the registry knows for its class.
     *
     * @param name the name of the parameter
     * @param type the class of the value
     * @param <T>  the type of the value
     * @return the parameter, to read its value with {@link CommandContext#get(Parameter)}
     */
    protected final <T> Parameter<T> required(String name, Class<T> type) {
        return parameter(Parameter.required(name, type));
    }

    /**
     * Declares a parameter the sender must give, parsed with an argument type.
     *
     * @param name         the name of the parameter
     * @param argumentType the argument type
     * @param <T>          the type of the value
     * @return the parameter
     */
    protected final <T> Parameter<T> required(String name, ArgumentType<S, T> argumentType) {
        return parameter(Parameter.required(name, argumentType));
    }

    /**
     * Declares a parameter the sender may leave out, without default value.
     *
     * @param name the name of the parameter
     * @param type the class of the value
     * @param <T>  the type of the value
     * @return the parameter, to read its value with {@link CommandContext#find(Parameter)}
     */
    protected final <T> Parameter<T> optional(String name, Class<T> type) {
        return parameter(Parameter.optional(name, type));
    }

    /**
     * Declares a parameter the sender may leave out, with the value used when they do.
     *
     * @param name         the name of the parameter
     * @param type         the class of the value
     * @param defaultValue the value used when the sender leaves it out
     * @param <T>          the type of the value
     * @return the parameter
     */
    protected final <T> Parameter<T> optional(String name, Class<T> type, T defaultValue) {
        return parameter(Parameter.optional(name, type, defaultValue));
    }

    /**
     * Declares a parameter the sender may leave out, parsed with an argument type, with the value used when
     * they do.
     *
     * @param name         the name of the parameter
     * @param argumentType the argument type
     * @param defaultValue the value used when the sender leaves it out
     * @param <T>          the type of the value
     * @return the parameter
     */
    protected final <T> Parameter<T> optional(String name, ArgumentType<S, T> argumentType, T defaultValue) {
        return parameter(Parameter.optional(name, argumentType, defaultValue));
    }

    /**
     * Declares a text parameter that receives the rest of the input, spaces included. It must be the last one.
     *
     * @param name the name of the parameter
     * @return the parameter
     */
    protected final Parameter<String> greedy(String name) {
        return parameter(Parameter.required(name, String.class).asGreedy());
    }

    /**
     * Declares a parameter built elsewhere, for instance with a description or metadata.
     *
     * @param parameter the parameter
     * @param <T>       the type of the value
     * @return the same parameter
     */
    protected final <T> Parameter<T> parameter(Parameter<T> parameter) {
        builder.argument(parameter);
        return parameter;
    }

    /**
     * Gives the suggestions of a parameter, in place of those of its argument type.
     *
     * @param parameter the parameter
     * @param provider  the suggestions
     */
    protected final void suggests(Parameter<?> parameter, SuggestionProvider<S> provider) {
        builder.suggests(parameter.name(), provider);
    }

    /**
     * Adds other names for the command.
     *
     * @param aliases the aliases
     */
    protected final void aliases(String... aliases) {
        builder.aliases(aliases);
    }

    /**
     * Sets the description of the command.
     *
     * @param description the description
     */
    protected final void description(String description) {
        builder.description(description);
    }

    /**
     * Sets the usage shown to the sender, in place of the generated one.
     *
     * @param usage the usage
     */
    protected final void usage(String usage) {
        builder.usage(usage);
    }

    /**
     * Sets the permission needed to run the command.
     *
     * @param permission the permission
     */
    protected final void permission(String permission) {
        builder.permission(permission);
    }

    /**
     * Adds a requirement the sender must meet.
     *
     * @param requirement the requirement
     */
    protected final void requires(Requirement<S> requirement) {
        builder.requires(requirement);
    }

    /**
     * Restricts the command to a type of sender, such as players.
     *
     * @param senderType the type the sender must have
     */
    protected final void senderType(Class<? extends S> senderType) {
        builder.senderType(senderType);
    }

    /**
     * Adds a subcommand written as a class.
     *
     * @param child the subcommand
     */
    protected final void subcommand(CommandDefinition<S> child) {
        builder.subcommand(child);
    }

    /**
     * Adds a subcommand already built.
     *
     * @param child the subcommand
     */
    protected final void subcommand(CommandNode<S> child) {
        builder.subcommand(child);
    }

    /**
     * Runs the command on the platform's pool instead of the thread of the call.
     */
    protected final void async() {
        builder.async();
    }

    /**
     * Takes the label of the command even if another plugin or the host already uses it.
     */
    protected final void takeOverLabel() {
        builder.takeOverLabel();
    }

    /**
     * Attaches a metadata value to the command.
     *
     * @param key   the key
     * @param value the value
     * @param <V>   the type of the value
     */
    protected final <V> void metadata(MetadataKey<V> key, V value) {
        builder.metadata(key, value);
    }
}
