package fr.traqueur.commands;

import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.InvalidCommandException;
import fr.traqueur.commands.description.CommandDescription;
import fr.traqueur.commands.internal.registry.BoundCommand;
import fr.traqueur.commands.internal.registry.CommandBinder;
import fr.traqueur.commands.internal.registry.CommandRegistry;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.spi.Platform;

import java.util.List;
import java.util.Objects;

/**
 * The commands of a plugin or a bot on one platform.
 * <p>
 * A manager is built once with {@link #builder(Platform)}, then registers and unregisters root commands. Its
 * methods are safe to call from any thread; the commands are read from an immutable snapshot replaced on each
 * change.
 * </p>
 *
 * @param <S> the type of the sender
 */
public final class CommandManager<S> {

    private final Platform<S> platform;
    private final ArgumentTypeRegistry<S> argumentTypes;
    private final CommandRegistry<S> registry;
    private final CommandRegistrar<S> registrar;
    private final Dispatcher<S> dispatcher;

    CommandManager(Platform<S> platform, ArgumentTypeRegistry<S> argumentTypes, CommandRegistry<S> registry,
                   CommandRegistrar<S> registrar, Dispatcher<S> dispatcher) {
        this.platform = platform;
        this.argumentTypes = argumentTypes;
        this.registry = registry;
        this.registrar = registrar;
        this.dispatcher = dispatcher;
    }

    /**
     * Starts building a manager on a platform.
     *
     * @param platform the platform
     * @param <S>      the type of the sender
     * @return the builder
     */
    public static <S> CommandManagerBuilder<S> builder(Platform<S> platform) {
        return new CommandManagerBuilder<>(platform);
    }

    /**
     * Registers a root command and its subcommands with the host.
     *
     * @param command the command
     * @throws InvalidCommandException if no argument type is known for one of its parameters
     * @throws IllegalStateException   if one of its labels is already used by a command of this manager
     */
    public void register(CommandNode<S> command) {
        Objects.requireNonNull(command, "command");
        BoundCommand<S> bound = new CommandBinder<>(argumentTypes).bind(command);
        registry.add(bound, added -> registrar.register(added.node(), dispatcher));
        registrar.refresh();
    }

    /**
     * Registers a root command written as a class.
     *
     * @param command the command
     * @throws InvalidCommandException if the command cannot work
     * @throws IllegalStateException   if one of its labels is already used by a command of this manager
     */
    public void register(CommandDefinition<S> command) {
        register(command.toNode());
    }

    /**
     * Replaces the root command of the same name, or registers the command if there is none.
     *
     * @param command the new command
     * @throws InvalidCommandException if no argument type is known for one of its parameters; the previous
     *                                 command is then kept
     */
    public void replace(CommandNode<S> command) {
        Objects.requireNonNull(command, "command");
        BoundCommand<S> bound = new CommandBinder<>(argumentTypes).bind(command);
        registry.remove(command.name());
        registry.add(bound, added -> registrar.register(added.node(), dispatcher));
        registrar.refresh();
    }

    /**
     * Unregisters a root command, and gives back a label it took to the previous command.
     *
     * @param name the name of the root command
     * @return {@code true} if a command of this name was registered
     */
    public boolean unregister(String name) {
        boolean removed = registry.remove(name).isPresent();
        if (removed) {
            registrar.refresh();
        }
        return removed;
    }

    /**
     * Unregisters every root command of this manager, for instance when the plugin is disabled.
     */
    public void unregisterAll() {
        if (!registry.clear().isEmpty()) {
            registrar.refresh();
        }
    }

    /**
     * Returns the registered root commands, in the order of registration.
     *
     * @return the root commands
     */
    public List<CommandNode<S>> commands() {
        return registry.snapshot().roots().stream().map(BoundCommand::node).toList();
    }

    /**
     * Describes the registered commands, to write the documentation or the help of the plugin.
     *
     * @return a description per root command
     */
    public List<CommandDescription> describe() {
        return commands().stream().map(CommandDescription::of).toList();
    }

    /**
     * Returns the argument types known by class. A type registered here applies to the commands registered
     * afterwards.
     *
     * @return the registry
     */
    public ArgumentTypeRegistry<S> argumentTypes() {
        return argumentTypes;
    }

    /**
     * Returns the pipeline that runs the commands, for an integration that calls it directly.
     *
     * @return the dispatcher
     */
    public Dispatcher<S> dispatcher() {
        return dispatcher;
    }

    /**
     * Returns the platform of this manager.
     *
     * @return the platform
     */
    public Platform<S> platform() {
        return platform;
    }
}
