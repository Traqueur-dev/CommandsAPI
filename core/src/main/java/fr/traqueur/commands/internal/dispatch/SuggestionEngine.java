package fr.traqueur.commands.internal.dispatch;

import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.internal.registry.BoundCommand;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.suggestion.Suggestion;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Gives the suggestions for the word being typed: the subcommands the sender may see, and the values
 * proposed for the parameter at this position. Only those that start with the word are kept.
 */
final class SuggestionEngine<S> {

    private final Router<S> router;
    private final AccessPolicy<S> access;
    private final PlatformLogger logger;

    SuggestionEngine(Router<S> router, AccessPolicy<S> access, PlatformLogger logger) {
        this.router = router;
        this.access = access;
        this.logger = logger;
    }

    List<Suggestion> suggest(S sender, String label, List<String> words) {
        if (words.isEmpty()) {
            return List.of();
        }
        String typing = words.getLast();
        Optional<Route<S>> found = router.route(label, words.subList(0, words.size() - 1));
        if (found.isEmpty() || !access.isVisible(sender, found.get().chain())) {
            return List.of();
        }
        Route<S> route = found.get();
        CommandNode<S> node = route.target().node();
        List<Suggestion> candidates = new ArrayList<>();
        int position = route.remaining().size();
        if (position == 0) {
            for (BoundCommand<S> child : route.target().children()) {
                if (access.isVisible(sender, List.of(child))) {
                    candidates.add(Suggestion.of(child.node().name()));
                }
            }
        }
        parameterAt(node, position).ifPresent(parameter -> candidates.addAll(values(sender, route.target(), parameter, typing)));
        return startingWith(candidates, typing);
    }

    List<Suggestion> suggest(S sender, List<String> path, String parameterName, String typing) {
        Optional<Route<S>> found = router.follow(path);
        if (found.isEmpty() || !access.isVisible(sender, found.get().chain())) {
            return List.of();
        }
        BoundCommand<S> command = found.get().target();
        return command.node().parameter(parameterName)
                .map(parameter -> startingWith(values(sender, command, parameter, typing), typing))
                .orElse(List.of());
    }

    private static Optional<Parameter<?>> parameterAt(CommandNode<?> node, int position) {
        List<Parameter<?>> parameters = node.parameters();
        if (!node.isExecutable() || parameters.isEmpty()) {
            return Optional.empty();
        }
        if (position < parameters.size()) {
            return Optional.of(parameters.get(position));
        }
        return parameters.getLast().isGreedy() ? Optional.of(parameters.getLast()) : Optional.empty();
    }

    private List<Suggestion> values(S sender, BoundCommand<S> command, Parameter<?> parameter, String typing) {
        try {
            return command.node().suggestions(parameter.name())
                    .map(provider -> provider.suggest(sender, typing))
                    .orElseGet(() -> command.type(parameter).suggest(sender, typing));
        } catch (RuntimeException e) {
            logger.error("The suggestions of '" + parameter.name() + "' in the command '" + command.node().name()
                    + "' threw an exception", e);
            return List.of();
        }
    }

    private static List<Suggestion> startingWith(List<Suggestion> candidates, String typing) {
        String prefix = typing.toLowerCase(Locale.ROOT);
        return candidates.stream()
                .filter(suggestion -> suggestion.text().toLowerCase(Locale.ROOT).startsWith(prefix))
                .distinct()
                .toList();
    }
}
