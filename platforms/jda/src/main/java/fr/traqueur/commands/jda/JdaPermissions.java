package fr.traqueur.commands.jda;

import fr.traqueur.commands.jda.internal.DiscordPermissions;
import net.dv8tion.jda.api.Permission;

/**
 * Tells whether a sender has the permission of a command. Discord has no permission nodes: a bot decides what the
 * permissions of its commands mean, by default the Discord permissions of the member.
 *
 * <pre>{@code
 * // A permission is the name of a role
 * JdaPermissions byRole = (sender, permission) -> sender instanceof GuildSender guild
 *         && guild.member().getRoles().stream().anyMatch(role -> role.getName().equals(permission));
 * }</pre>
 */
@FunctionalInterface
public interface JdaPermissions {

    /**
     * The Discord permissions: a permission is the name of a {@link Permission}, such as {@code BAN_MEMBERS},
     * which the member must have in the channel of the command. Outside of a guild, no one has a permission.
     * <p>
     * With these permissions, the platform refuses a command whose permission is not a Discord one, and tells
     * Discord the permission of each root command, which hides it from the members without it.
     * </p>
     *
     * @return the permissions
     */
    static JdaPermissions discord() {
        return DiscordPermissions.INSTANCE;
    }

    /**
     * Tells whether a sender has a permission.
     *
     * @param sender     the sender
     * @param permission the permission of a command
     * @return {@code true} if the sender has it
     */
    boolean has(JdaSender sender, String permission);
}
