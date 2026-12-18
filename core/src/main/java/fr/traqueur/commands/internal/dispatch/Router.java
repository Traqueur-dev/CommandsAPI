package fr.traqueur.commands.internal.dispatch;

import fr.traqueur.commands.internal.registry.BoundCommand;
import fr.traqueur.commands.internal.registry.CommandRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Finds the command an input leads to. A word that names a subcommand always leads to it. */
final class Router<S> {

    private final CommandRegistry<S> registry;

    Router(CommandRegistry<S> registry) {
        this.registry = registry;
    }

    /** Follows the words while they name subcommands; the other words are left for the arguments. */
    Optional<Route<S>> route(String label, List<String> words) {
        return registry.snapshot().find(label).map(root -> {
            List<BoundCommand<S>> chain = new ArrayList<>(List.of(root));
            List<String> path = new ArrayList<>(List.of(label));
            int index = 0;
            while (index < words.size()) {
                Optional<BoundCommand<S>> child = chain.getLast().child(words.get(index));
                if (child.isEmpty()) {
                    break;
                }
                chain.add(child.get());
                path.add(words.get(index));
                index++;
            }
            return new Route<>(chain, path, words.subList(index, words.size()));
        });
    }

    /** Follows a path whose every label must name a command. */
    Optional<Route<S>> follow(List<String> path) {
        Optional<BoundCommand<S>> current = registry.snapshot().find(path.getFirst());
        List<BoundCommand<S>> chain = new ArrayList<>();
        for (int i = 0; current.isPresent(); i++) {
            chain.add(current.get());
            if (i + 1 == path.size()) {
                return Optional.of(new Route<>(chain, path, List.of()));
            }
            current = current.get().child(path.get(i + 1));
        }
        return Optional.empty();
    }
}
