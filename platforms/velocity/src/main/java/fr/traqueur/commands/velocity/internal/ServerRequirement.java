package fr.traqueur.commands.velocity.internal;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.velocity.VelocityMessageKeys;

/** The sender is a player connected to a backend server. */
public final class ServerRequirement implements Requirement<CommandSource> {

    private final String server;

    /**
     * Creates the requirement.
     *
     * @param server the name of the backend server
     */
    public ServerRequirement(String server) {
        this.server = server;
    }

    @Override
    public boolean test(CommandSource sender) {
        return sender instanceof Player player && player.getCurrentServer()
                .map(connection -> connection.getServerInfo().getName().equalsIgnoreCase(server))
                .orElse(false);
    }

    @Override
    public String name() {
        return "on server " + server;
    }

    @Override
    public Message failure(CommandSource sender) {
        return VelocityMessageKeys.REQUIREMENT_SERVER.with("server", server);
    }
}
