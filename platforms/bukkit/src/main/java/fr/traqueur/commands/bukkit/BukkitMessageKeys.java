package fr.traqueur.commands.bukkit;

import fr.traqueur.commands.message.MessageKey;

import java.util.Map;

/**
 * The keys of the messages of the Bukkit platform. The platform gives an English text for each; a plugin replaces
 * them with its own {@link fr.traqueur.commands.message.MessageSource}.
 */
public final class BukkitMessageKeys {

    /** No online player has the name given; value: {@code input}. */
    public static final MessageKey PLAYER_NOT_FOUND = MessageKey.of("bukkit.argument.player.not-found");

    /** No player with the name given has played on the server; value: {@code input}. */
    public static final MessageKey PLAYER_UNKNOWN = MessageKey.of("bukkit.argument.player.unknown");

    /** No loaded world has the name given; value: {@code input}. */
    public static final MessageKey WORLD_NOT_FOUND = MessageKey.of("bukkit.argument.world.not-found");

    /** The sender is not a player in the world of the command; value: {@code world}. */
    public static final MessageKey REQUIREMENT_WORLD = MessageKey.of("bukkit.requirement.world");

    /** The sender is not a player in the zone of the command; values: {@code world}, {@code from}, {@code to}. */
    public static final MessageKey REQUIREMENT_ZONE = MessageKey.of("bukkit.requirement.zone");

    static final Map<String, String> TEXTS = Map.of(
            PLAYER_NOT_FOUND.id(), "No player named '{input}' is online.",
            PLAYER_UNKNOWN.id(), "No player named '{input}' has played on this server.",
            WORLD_NOT_FOUND.id(), "No world is named '{input}'.",
            REQUIREMENT_WORLD.id(), "You must be in the world {world} to use this command.",
            REQUIREMENT_ZONE.id(), "You must be in {world}, between {from} and {to}, to use this command.");

    private BukkitMessageKeys() {
    }
}
