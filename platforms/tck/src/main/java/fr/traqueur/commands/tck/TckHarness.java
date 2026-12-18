package fr.traqueur.commands.tck;

import fr.traqueur.commands.CommandManagerBuilder;
import fr.traqueur.commands.spi.Platform;

import java.util.List;

/**
 * What the suite needs from a platform: senders, the messages they receive, and the host's own way of
 * running and completing a command.
 * <p>
 * The suite creates one harness per test. {@link #execute(Object, String)} and {@link #suggest(Object, String)}
 * must go through the host, as a real command would (the command map, the proxy, the gateway), not through the
 * dispatcher directly: that is what the suite checks.
 * </p>
 *
 * @param <S> the type of the sender
 */
public interface TckHarness<S> {

    /**
     * Returns the platform under test, new for this test.
     *
     * @return the platform
     */
    Platform<S> platform();

    /**
     * Creates a player, or the equivalent sender of the platform, with permissions.
     *
     * @param name        the name of the player
     * @param permissions the permissions the player has
     * @return the player
     */
    S player(String name, String... permissions);

    /**
     * Returns a sender that is not a player, such as the console. It has every permission.
     *
     * @return the console
     */
    S console();

    /**
     * Returns the type of the senders {@link #player(String, String...)} creates.
     *
     * @return the type of player
     */
    Class<? extends S> playerType();

    /**
     * Returns the plain text of the messages a sender received, in order.
     *
     * @param sender the sender
     * @return the messages
     */
    List<String> messages(S sender);

    /**
     * Runs a command line as the host would.
     *
     * @param sender      the sender
     * @param commandLine the command, without the leading slash, such as {@code "give alice 3"}
     */
    void execute(S sender, String commandLine);

    /**
     * Asks the host for the suggestions of a command line.
     *
     * @param sender      the sender
     * @param commandLine the command so far; the text after its last space is the word being typed
     * @return the suggested words
     */
    List<String> suggest(S sender, String commandLine);

    /**
     * Tells whether the host knows a label.
     *
     * @param label the label
     * @return {@code true} if running the label reaches a command
     */
    boolean isRegistered(String label);

    /**
     * Registers a command of another plugin, or of the host, under a label.
     *
     * @param label the label
     */
    void registerForeignCommand(String label);

    /**
     * Tells whether a label runs the command registered by {@link #registerForeignCommand(String)}.
     *
     * @param label the label
     * @return {@code true} if the foreign command owns the label
     */
    boolean runsForeignCommand(String label);

    /**
     * Tells whether the host gives a taken label back to its holder when the command that took it is unregistered.
     * A host whose API does not hand out the command it replaces, such as Velocity, cannot.
     *
     * @return {@code true} by default
     */
    default boolean restoresTakenLabels() {
        return true;
    }

    /**
     * Tells whether other plugins, or the host itself, register commands next to the manager's, so that a label
     * can already be in use. A host where the manager owns every command of its scope, such as the slash
     * commands of a Discord bot, does not: the scenarios of labels in use are then skipped.
     *
     * @return {@code true} by default
     */
    default boolean hasForeignCommands() {
        return true;
    }

    /**
     * Tells whether the host asks the manager to complete the names of subcommands. A host that shows them from
     * the schema it was given, such as the Discord client, does not ask, and cannot hide one per sender: the
     * scenario of subcommand completion is then skipped. The values of the arguments are always completed.
     *
     * @return {@code true} by default
     */
    default boolean completesSubcommands() {
        return true;
    }

    /**
     * Completes the manager of each scenario, such as with the addon that the platform runs with.
     *
     * @param builder the builder of the manager, with the scenario's texts already given
     * @return the builder
     */
    default CommandManagerBuilder<S> configure(CommandManagerBuilder<S> builder) {
        return builder;
    }

    /**
     * Waits until the asynchronous commands submitted so far have finished.
     *
     * @throws InterruptedException if the wait is interrupted
     */
    default void awaitAsync() throws InterruptedException {
    }
}
