package fr.traqueur.commands.bukkit;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.bukkit.internal.OfflinePlayerType;
import fr.traqueur.commands.bukkit.internal.PlayerType;
import fr.traqueur.commands.bukkit.internal.WorldType;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The argument types of the Bukkit platform. The platform registers them for {@link Player},
 * {@link OfflinePlayer} and {@link World}, so a parameter of one of these classes needs no type.
 */
public final class BukkitArgumentTypes {

    private BukkitArgumentTypes() {
    }

    /**
     * An online player, by exact name. A player hidden from the sender is neither found nor suggested.
     *
     * @return the type, failing with {@link BukkitMessageKeys#PLAYER_NOT_FOUND}
     */
    public static ArgumentType<CommandSender, Player> player() {
        return new PlayerType(Bukkit::getServer);
    }

    /**
     * A player who has played on the server, by name, ignoring case. The name is not looked up on the Mojang
     * servers, so a player who never joined is not found.
     *
     * @return the type, failing with {@link BukkitMessageKeys#PLAYER_UNKNOWN}
     */
    public static ArgumentType<CommandSender, OfflinePlayer> offlinePlayer() {
        return new OfflinePlayerType(Bukkit::getServer);
    }

    /**
     * A loaded world, by name.
     *
     * @return the type, failing with {@link BukkitMessageKeys#WORLD_NOT_FOUND}
     */
    public static ArgumentType<CommandSender, World> world() {
        return new WorldType(Bukkit::getServer);
    }
}
