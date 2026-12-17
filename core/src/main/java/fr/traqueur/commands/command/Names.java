package fr.traqueur.commands.command;

import java.util.Objects;

/** Checks the names of commands, aliases and parameters. */
final class Names {

    private Names() {
    }

    /**
     * Returns the name if it is a single non-empty word.
     *
     * @throws IllegalArgumentException otherwise
     */
    static String check(String name, String what) {
        Objects.requireNonNull(name, what);
        if (name.isEmpty() || name.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Invalid " + what + " '" + name + "': it must be one word, without space");
        }
        return name;
    }
}
