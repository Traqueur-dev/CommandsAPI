package fr.traqueur.commands.command;

import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * What a command receives when it runs: the sender, the command, and the parsed arguments.
 * <p>
 * Arguments are read by {@link Parameter}, typed without a cast, or by name, the type then being inferred
 * from the variable it is assigned to: the library has already parsed the value with the declared type.
 * </p>
 *
 * @param <S> the type of the sender
 */
public interface CommandContext<S> {

    /**
     * Returns the sender of the command.
     *
     * @return the sender
     */
    S sender();

    /**
     * Returns the command that runs.
     *
     * @return the command
     */
    CommandNode<S> command();

    /**
     * Returns the label the sender typed for the command: its name or one of its aliases.
     *
     * @return the label
     */
    String label();

    /**
     * Returns the value of a parameter, or its default value if the sender left it out.
     *
     * @param parameter a parameter of the command
     * @param <T>       the type of the value
     * @return the value
     * @throws NoSuchElementException   if the sender left out an optional parameter that has no default value
     * @throws IllegalArgumentException if the parameter does not belong to the command
     */
    <T> T get(Parameter<T> parameter);

    /**
     * Returns the value of a parameter, or its default value if the sender left it out.
     *
     * @param parameter a parameter of the command
     * @param <T>       the type of the value
     * @return the value, or empty if the sender left out an optional parameter that has no default value
     * @throws IllegalArgumentException if the parameter does not belong to the command
     */
    <T> Optional<T> find(Parameter<T> parameter);

    /**
     * Returns the value of a parameter by name, or its default value if the sender left it out.
     *
     * @param name the name of a parameter of the command
     * @param <T>  the type of the value, inferred from the assignment
     * @return the value
     * @throws NoSuchElementException   if the sender left out an optional parameter that has no default value
     * @throws IllegalArgumentException if the command has no parameter of this name
     * @throws ClassCastException       if the value is not of the inferred type
     */
    <T> T get(String name);

    /**
     * Returns the value of a parameter by name, or its default value if the sender left it out.
     *
     * @param name the name of a parameter of the command
     * @param <T>  the type of the value, inferred from the assignment
     * @return the value, or empty if the sender left out an optional parameter that has no default value
     * @throws IllegalArgumentException if the command has no parameter of this name
     */
    <T> Optional<T> find(String name);

    /**
     * Tells whether the sender gave a parameter.
     *
     * @param name the name of a parameter of the command
     * @return {@code true} if the sender gave it, {@code false} if they left it out
     * @throws IllegalArgumentException if the command has no parameter of this name
     */
    boolean has(String name);
}
