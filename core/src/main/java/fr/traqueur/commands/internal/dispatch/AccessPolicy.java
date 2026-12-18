package fr.traqueur.commands.internal.dispatch;

import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.failure.CommandFailure;
import fr.traqueur.commands.internal.registry.BoundCommand;
import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.spi.SenderAccess;

import java.util.List;
import java.util.Optional;

/**
 * Checks the sender against each command from the root to the target: type of sender, permission, then
 * requirements, in this order everywhere.
 */
final class AccessPolicy<S> {

    private final SenderAccess<S> senders;

    AccessPolicy(SenderAccess<S> senders) {
        this.senders = senders;
    }

    Optional<CommandFailure> check(S sender, List<BoundCommand<S>> chain) {
        for (BoundCommand<S> command : chain) {
            Optional<CommandFailure> failure = visibility(sender, command.node()).or(() -> requirements(sender, command.node()));
            if (failure.isPresent()) {
                return failure;
            }
        }
        return Optional.empty();
    }

    boolean isVisible(S sender, List<BoundCommand<S>> chain) {
        return chain.stream().allMatch(command -> visibility(sender, command.node()).isEmpty());
    }

    private Optional<CommandFailure> visibility(S sender, CommandNode<S> node) {
        if (node.senderType().isPresent() && !node.senderType().get().isInstance(sender)) {
            Class<?> expected = node.senderType().get();
            return Optional.of(new CommandFailure.WrongSender(node, expected, senders.typeName(expected)));
        }
        if (node.permission().isPresent() && !senders.hasPermission(sender, node.permission().get())) {
            return Optional.of(new CommandFailure.NoPermission(node, node.permission().get()));
        }
        return Optional.empty();
    }

    private Optional<CommandFailure> requirements(S sender, CommandNode<S> node) {
        for (Requirement<S> requirement : node.requirements()) {
            if (!requirement.test(sender)) {
                return Optional.of(new CommandFailure.RequirementFailed(node, requirement, requirement.failure(sender)));
            }
        }
        return Optional.empty();
    }
}
