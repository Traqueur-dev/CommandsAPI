package fr.traqueur.commands.brigadier;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import java.util.Objects;

/**
 * An argument a host parses itself, such as Paper's player selector: the node takes the host's type, and the
 * value the command receives is the one the host resolves.
 *
 * @param type     the Brigadier type of the node
 * @param resolver resolves the value from the context of the command, by the name of the argument
 * @param <C>      the type of the Brigadier source
 */
public record NativeArgument<C>(ArgumentType<?> type, Resolver<C> resolver) {

    /**
     * Checks the parts.
     *
     * @param type     the Brigadier type of the node
     * @param resolver resolves the value from the context of the command
     */
    public NativeArgument {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(resolver, "resolver");
    }

    /**
     * Resolves the value of a native argument.
     *
     * @param <C> the type of the Brigadier source
     */
    @FunctionalInterface
    public interface Resolver<C> {

        /**
         * Resolves the value of an argument.
         *
         * @param context the context of the command
         * @param name    the name of the argument
         * @return the value, of the class of the parameter
         * @throws CommandSyntaxException if the host cannot resolve it, such as a selector matching nobody
         */
        Object resolve(CommandContext<C> context, String name) throws CommandSyntaxException;
    }
}
