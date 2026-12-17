package fr.traqueur.commands.brigadier;

/** Who checks the arguments and the permissions, and so whose messages a sender reads. */
public enum MessageMode {

    /**
     * The client and Brigadier do: the arguments are typed nodes (numbers, booleans, words, greedy strings,
     * native types of the host), the client colours them and refuses a wrong value before sending, and a command
     * the sender cannot use is hidden and answers as unknown. Brigadier's messages tell what is wrong; the
     * library's messages are left for what Brigadier cannot know: requirements, errors in the command.
     */
    STRICT,

    /**
     * The library does: each command takes the rest of the line as one argument, and the library routes, parses,
     * checks and answers with its own messages, as on a command map. The suggestions come from the library and
     * leave out what the sender cannot use; the commands themselves are not hidden, so that the sender reads why
     * one is refused.
     */
    LIBRARY
}
