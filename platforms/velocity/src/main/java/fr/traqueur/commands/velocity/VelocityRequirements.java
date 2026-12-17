package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.CommandSource;
import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.velocity.internal.ServerRequirement;

import java.util.Objects;

/** The requirements of the Velocity platform. */
public final class VelocityRequirements {

    private VelocityRequirements() {
    }

    /**
     * The sender is a player connected to a backend server; the console never is.
     *
     * @param server the name of the server, ignoring case
     * @return the requirement, failing with {@link VelocityMessageKeys#REQUIREMENT_SERVER}
     */
    public static Requirement<CommandSource> onServer(String server) {
        return new ServerRequirement(Objects.requireNonNull(server, "server"));
    }
}
