package fr.traqueur.commands.velocity;

import fr.traqueur.commands.message.MessageKey;

import java.util.Map;

/**
 * The keys of the messages of the Velocity platform. The platform gives an English text for each; a plugin
 * replaces them with its own {@link fr.traqueur.commands.message.MessageSource}.
 */
public final class VelocityMessageKeys {

    /** No player with the name given is connected to the proxy; value: {@code input}. */
    public static final MessageKey PLAYER_NOT_FOUND = MessageKey.of("velocity.argument.player.not-found");

    /** No backend server has the name given; value: {@code input}. */
    public static final MessageKey SERVER_NOT_FOUND = MessageKey.of("velocity.argument.server.not-found");

    /** The sender is not a player on the server of the command; value: {@code server}. */
    public static final MessageKey REQUIREMENT_SERVER = MessageKey.of("velocity.requirement.server");

    static final Map<String, String> TEXTS = Map.of(
            PLAYER_NOT_FOUND.id(), "No player named '{input}' is online.",
            SERVER_NOT_FOUND.id(), "No server is named '{input}'.",
            REQUIREMENT_SERVER.id(), "You must be on the server {server} to use this command.");

    private VelocityMessageKeys() {
    }
}
