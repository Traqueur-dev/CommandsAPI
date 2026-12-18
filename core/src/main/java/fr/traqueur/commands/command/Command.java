package fr.traqueur.commands.command;

/**
 * The entry point of the builder style.
 *
 * <pre>{@code
 * CommandNode<CommandSender> give = Command.<CommandSender>named("give")
 *     .permission("shop.give")
 *     .argument("target", Player.class)
 *     .argument(Parameter.optional("amount", ArgumentTypes.integer(1, 64), 1))
 *     .executes(ctx -> {
 *         Player target = ctx.get("target");
 *         int amount = ctx.get("amount");
 *         // ...
 *     })
 *     .build();
 * }</pre>
 */
public final class Command {

    private Command() {
    }

    /**
     * Starts building a command.
     *
     * @param name the name of the command, one word
     * @param <S>  the type of the sender
     * @return the builder
     * @throws IllegalArgumentException if the name is empty or contains a space
     */
    public static <S> CommandBuilder<S> named(String name) {
        return new CommandBuilder<>(name);
    }
}
