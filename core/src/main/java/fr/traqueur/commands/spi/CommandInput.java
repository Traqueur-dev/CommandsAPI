package fr.traqueur.commands.spi;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A command as the host gives it to the dispatcher.
 */
public sealed interface CommandInput {

    /**
     * A command typed as text, split into words: the root label, then the arguments. This is what a command
     * map or a raw command gives.
     *
     * @param label     the root label the sender typed
     * @param arguments the words after the label
     * @return the input
     */
    static CommandInput tokens(String label, List<String> arguments) {
        return new Tokens(label, arguments);
    }

    /**
     * A command whose path and arguments the host already separated, such as Brigadier or Discord. A value
     * that is a {@code String} is parsed by the argument type of its parameter; any other value is taken as the
     * parsed value and must have the type of its parameter.
     *
     * @param path      the labels of the command, from the root to the subcommand that runs
     * @param arguments the values of the arguments by parameter name
     * @return the input
     */
    static CommandInput named(List<String> path, Map<String, Object> arguments) {
        return new Named(path, arguments);
    }

    /**
     * Returns the root label the sender typed.
     *
     * @return the label
     */
    String label();

    /**
     * A command typed as text.
     *
     * @param label     the root label
     * @param arguments the words after the label
     */
    record Tokens(String label, List<String> arguments) implements CommandInput {
        /**
         * Creates the input.
         *
         * @param label     the root label
         * @param arguments the words after the label
         */
        public Tokens {
            Objects.requireNonNull(label, "label");
            arguments = List.copyOf(arguments);
        }
    }

    /**
     * A command with its path and arguments already separated.
     *
     * @param path      the labels from the root to the subcommand that runs, at least one
     * @param arguments the values by parameter name
     */
    record Named(List<String> path, Map<String, Object> arguments) implements CommandInput {
        /**
         * Creates the input.
         *
         * @param path      the labels from the root to the subcommand that runs
         * @param arguments the values by parameter name
         * @throws IllegalArgumentException if the path is empty
         */
        public Named {
            path = List.copyOf(path);
            arguments = Map.copyOf(arguments);
            if (path.isEmpty()) {
                throw new IllegalArgumentException("A command path needs at least the root label");
            }
        }

        @Override
        public String label() {
            return path.getFirst();
        }
    }
}
