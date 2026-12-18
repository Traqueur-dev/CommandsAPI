package fr.traqueur.commands.jda.internal;

import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.InvalidCommandException;
import fr.traqueur.commands.jda.JdaSender;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.spi.PlatformLogger;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * Turns the root commands into slash commands, and keeps them for the interactions that run them.
 *
 * <p>The manager owns every slash command of its scope: the global commands of the bot, or those of one guild. A
 * slash command it does not have is removed from Discord at the next sync.</p>
 */
public final class SlashRegistrar implements CommandRegistrar<JdaSender> {

    private final Function<ArgumentTypeRegistry<JdaSender>, SlashSchema> schemas;
    private final List<Entry> entries = new CopyOnWriteArrayList<>();
    private SlashSchema schema;
    private CommandSync sync;

    /**
     * Creates the registrar.
     *
     * @param schemas creates the schema of the manager, from its argument types
     */
    public SlashRegistrar(Function<ArgumentTypeRegistry<JdaSender>, SlashSchema> schemas) {
        this.schemas = schemas;
    }

    /**
     * Gives the argument types of the manager, before it registers a command.
     *
     * @param types the argument types
     * @throws IllegalStateException if a manager already uses this platform
     */
    public synchronized void bind(ArgumentTypeRegistry<JdaSender> types) {
        if (schema != null) {
            throw new IllegalStateException("A JdaPlatform serves one command manager: create a platform per manager");
        }
        schema = schemas.apply(types);
    }

    /**
     * Gives the sync that sends the commands to Discord.
     *
     * @param sync the sync
     */
    public void sync(CommandSync sync) {
        this.sync = sync;
    }

    @Override
    public synchronized Registration register(CommandNode<JdaSender> root, Dispatcher<JdaSender> dispatcher) {
        if (schema == null) {
            throw new IllegalStateException("The platform was not given to a command manager");
        }
        List<SlashCommandData> commands = schema.build(root);
        int total = entries.stream().mapToInt(entry -> entry.commands().size()).sum() + commands.size();
        if (total > SlashSchema.MAX_COMMANDS) {
            throw new InvalidCommandException(root.name(), "Discord takes " + SlashSchema.MAX_COMMANDS
                    + " slash commands at most, and this one would make " + total + " (each alias counts)");
        }
        Entry entry = new Entry(root, dispatcher, commands);
        entries.add(entry);
        return () -> entries.remove(entry);
    }

    @Override
    public void refresh() {
        Objects.requireNonNull(sync, "sync").request();
    }

    /**
     * Returns the slash commands of the registered root commands.
     *
     * @return the commands
     */
    public List<SlashCommandData> commands() {
        List<SlashCommandData> commands = new ArrayList<>();
        entries.forEach(entry -> commands.addAll(entry.commands()));
        return commands;
    }

    /**
     * Finds the root command of a slash command.
     *
     * @param name the name of the slash command
     * @return the root command and its dispatcher
     */
    public Optional<Entry> entry(String name) {
        return entries.stream().filter(entry -> entry.root().isNamed(name)).findFirst();
    }

    /**
     * Follows a path of labels from a root command.
     *
     * @param root the root command
     * @param path the labels, the first one naming the root command
     * @return the commands on the path, from the root; empty if a label names no subcommand
     */
    public static Optional<List<CommandNode<JdaSender>>> chain(CommandNode<JdaSender> root, List<String> path) {
        List<CommandNode<JdaSender>> chain = new ArrayList<>();
        CommandNode<JdaSender> current = root;
        chain.add(current);
        for (String label : path.subList(1, path.size())) {
            String lower = label.toLowerCase(Locale.ROOT);
            Optional<CommandNode<JdaSender>> child = current.children().stream()
                    .filter(candidate -> candidate.isNamed(lower))
                    .findFirst();
            if (child.isEmpty()) {
                return Optional.empty();
            }
            current = child.get();
            chain.add(current);
        }
        return Optional.of(chain);
    }

    /**
     * A registered root command.
     *
     * @param root       the root command
     * @param dispatcher the dispatcher of its manager
     * @param commands   its slash commands, one per label
     */
    public record Entry(CommandNode<JdaSender> root, Dispatcher<JdaSender> dispatcher, List<SlashCommandData> commands) {
    }
}
