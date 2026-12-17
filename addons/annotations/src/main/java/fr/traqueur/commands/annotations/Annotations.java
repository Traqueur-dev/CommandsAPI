package fr.traqueur.commands.annotations;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.annotations.internal.ClassScanner;
import fr.traqueur.commands.annotations.internal.NodeAssembler;
import fr.traqueur.commands.annotations.internal.ScannedCommand;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.InvalidCommandException;
import fr.traqueur.commands.requirement.Requirement;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Registers the commands written as annotated methods.
 * <p>
 * A class annotated with {@link Command} is one root command: {@link Execute} runs it, {@link Subcommand} adds a
 * subcommand by its path. In a class without {@code @Command}, each method annotated with {@code @Command} is a
 * root command. The first parameter of a method is always the sender: its type, the sender type of the platform
 * or a subtype, sets who may run the command. The other parameters are the arguments, in order, except a
 * {@link fr.traqueur.commands.command.CommandContext} and the types an {@link #injector(Class, ParameterInjector)
 * injector} gives.
 * </p>
 * <p>
 * Everything is checked when the commands are registered, and an error names the method and the parameter at
 * fault. Nothing is registered when one command is wrong.
 * </p>
 *
 * @param <S> the type of the sender
 */
public final class Annotations<S> {

    private final CommandManager<S> manager;
    private final Map<Class<?>, Requirement<S>> requirements = new LinkedHashMap<>();
    private final Map<Class<?>, ParameterInjector<S, ?>> injectors = new LinkedHashMap<>();

    private Annotations(CommandManager<S> manager) {
        this.manager = manager;
    }

    /**
     * Creates the registrar of annotated commands of a manager.
     *
     * @param manager the manager that receives the commands
     * @param <S>     the type of the sender
     * @return the registrar
     */
    public static <S> Annotations<S> of(CommandManager<S> manager) {
        return new Annotations<>(Objects.requireNonNull(manager, "manager"));
    }

    /**
     * Gives the instance {@link Requires} uses for a class, in place of one created by its constructor.
     *
     * @param type        the class named in {@code @Requires}
     * @param requirement the instance
     * @param <R>         the type of the requirement
     * @return this registrar
     */
    public <R extends Requirement<S>> Annotations<S> requirement(Class<R> type, R requirement) {
        requirements.put(Objects.requireNonNull(type, "type"), Objects.requireNonNull(requirement, "requirement"));
        return this;
    }

    /**
     * Gives the methods the parameters of a type, with a value of the plugin's own.
     *
     * @param type     the type of the parameters
     * @param injector gives the value at each run
     * @param <T>      the type of the value
     * @return this registrar
     */
    public <T> Annotations<S> injector(Class<T> type, ParameterInjector<S, ? extends T> injector) {
        injectors.put(Objects.requireNonNull(type, "type"), Objects.requireNonNull(injector, "injector"));
        return this;
    }

    /**
     * Registers the commands of objects.
     *
     * @param containers the objects whose classes hold the annotated methods
     * @return the commands registered
     * @throws InvalidCommandException if a command is wrong: nothing is registered
     */
    public List<CommandNode<S>> register(Object... containers) {
        NodeAssembler<S> assembler = new NodeAssembler<>(manager.platform().senderType(), manager.argumentTypes(),
                Map.copyOf(requirements), Map.copyOf(injectors));
        List<CommandNode<S>> nodes = new ArrayList<>();
        for (Object container : containers) {
            for (ScannedCommand command : ClassScanner.scan(Objects.requireNonNull(container, "container"))) {
                nodes.add(assembler.assemble(command));
            }
        }
        Set<String> names = new HashSet<>();
        manager.commands().forEach(command -> names.add(command.name()));
        for (CommandNode<S> node : nodes) {
            if (!names.add(node.name())) {
                throw new InvalidCommandException(node.name(), "a command of this name is already registered");
            }
        }
        nodes.forEach(manager::register);
        return List.copyOf(nodes);
    }
}
