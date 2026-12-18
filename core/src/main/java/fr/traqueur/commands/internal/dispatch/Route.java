package fr.traqueur.commands.internal.dispatch;

import fr.traqueur.commands.internal.registry.BoundCommand;

import java.util.List;

/**
 * Where an input leads: the commands from the root to the target, the labels the sender typed for them, and
 * the words left for the target's arguments.
 */
record Route<S>(List<BoundCommand<S>> chain, List<String> path, List<String> remaining) {

    Route {
        chain = List.copyOf(chain);
        path = List.copyOf(path);
        remaining = List.copyOf(remaining);
    }

    BoundCommand<S> target() {
        return chain.getLast();
    }
}
