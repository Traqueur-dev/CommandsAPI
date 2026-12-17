package fr.traqueur.commands.velocity.internal;

import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandSource;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.LabelPolicy;
import fr.traqueur.commands.spi.PlatformLogger;

import java.util.List;

/**
 * Chooses the labels a root command gets in the proxy. Velocity replaces the command of a label registered again,
 * and has no prefixed labels: a label in use is left out, unless the command takes it over. Velocity cannot give
 * a taken label back, as its API does not hand out the command it replaces.
 */
public final class ProxyLabels {

    private ProxyLabels() {
    }

    /**
     * Returns the labels of a command that it may hold, and warns about the others.
     *
     * @param root     the root command
     * @param commands the proxy's command manager
     * @param logger   where the warnings go
     * @return the labels, the first one being the main label; empty if every label is in use
     */
    public static List<String> available(CommandNode<CommandSource> root, CommandManager commands, PlatformLogger logger) {
        boolean takeOver = root.labelPolicy() == LabelPolicy.TAKE_OVER;
        List<String> labels = root.labels().stream()
                .filter(label -> {
                    if (!commands.hasCommand(label)) {
                        return true;
                    }
                    if (takeOver) {
                        logger.warn("The label '" + label + "' is taken over from another command:"
                                + " Velocity cannot give it back when the command is unregistered.");
                        return true;
                    }
                    logger.warn("The label '" + label + "' is already used by another command, which keeps it."
                            + " Use takeOverLabel() to take the label.");
                    return false;
                })
                .toList();
        if (labels.isEmpty()) {
            logger.warn("The command '" + root.name() + "' is not registered: all its labels are in use.");
        }
        return labels;
    }
}
