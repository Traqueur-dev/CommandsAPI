package fr.traqueur.commands.spi;

import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.failure.CommandFailure;
import fr.traqueur.commands.suggestion.Suggestion;

import java.util.List;
import java.util.Objects;

/**
 * Runs commands and gives suggestions: the one pipeline every platform calls.
 * <p>
 * The dispatcher routes the input to a command, checks the sender (type, permission, requirements, from the
 * root to the subcommand), parses the arguments and runs the command, on the calling thread or on the
 * platform's pool for an asynchronous command. A failure is reported to the sender by the dispatcher itself;
 * the result only tells the platform what happened. It is safe to call from any thread.
 * </p>
 *
 * @param <S> the type of the sender
 */
public interface Dispatcher<S> {

    /**
     * Runs a command.
     *
     * @param sender the sender
     * @param input  the command
     * @return what happened
     */
    Result dispatch(S sender, CommandInput input);

    /**
     * Gives the suggestions for the last word of a command typed as text.
     *
     * @param sender the sender who types
     * @param input  the command so far; its last argument is the word being typed, possibly empty
     * @return the suggestions that start with the word being typed, ignoring case
     */
    List<Suggestion> suggest(S sender, CommandInput.Tokens input);

    /**
     * Gives the suggestions for one argument, for the platforms that know which argument is typed.
     *
     * @param sender    the sender who types
     * @param path      the labels from the root to the command
     * @param parameter the name of the parameter
     * @param input     what the sender typed for it so far, possibly empty
     * @return the suggestions that start with the input, ignoring case
     */
    List<Suggestion> suggest(S sender, List<String> path, String parameter, String input);

    /**
     * Tells whether a sender may see a command: it has the type of sender and the permission the command and
     * its parents need. Requirements are not checked, so that a platform can call this often.
     *
     * @param sender the sender
     * @param path   the labels from the root to the command
     * @return {@code true} if the command should be shown to the sender
     */
    boolean isVisible(S sender, List<String> path);

    /**
     * What a dispatch did.
     */
    sealed interface Result {

        /**
         * Tells whether the command ran or was submitted to run.
         *
         * @return {@code true} if no failure stopped it
         */
        default boolean isSuccess() {
            return this instanceof Accepted;
        }

        /**
         * The command ran on the calling thread, or was submitted to the platform's pool.
         *
         * @param command the command
         */
        record Accepted(CommandNode<?> command) implements Result {
            /**
             * Creates the result.
             *
             * @param command the command
             */
            public Accepted {
                Objects.requireNonNull(command, "command");
            }
        }

        /**
         * The command did not run, or failed on the calling thread; the sender received the failure's message.
         *
         * @param failure the failure
         */
        record Rejected(CommandFailure failure) implements Result {
            /**
             * Creates the result.
             *
             * @param failure the failure
             */
            public Rejected {
                Objects.requireNonNull(failure, "failure");
            }
        }
    }
}
