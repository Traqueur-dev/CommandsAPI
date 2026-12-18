package fr.traqueur.commands.jda.internal;

import fr.traqueur.commands.jda.GuildSender;
import fr.traqueur.commands.jda.JdaPermissions;
import fr.traqueur.commands.jda.JdaSender;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;

import java.util.Locale;
import java.util.Optional;

/** The Discord permissions of the member, in the channel of the command. */
public final class DiscordPermissions implements JdaPermissions {

    /** The only instance. */
    public static final DiscordPermissions INSTANCE = new DiscordPermissions();

    private DiscordPermissions() {
    }

    /**
     * Finds the Discord permission of a name, ignoring case.
     *
     * @param name the name, such as {@code ban_members}
     * @return the permission, if there is one of this name
     */
    public static Optional<Permission> parse(String name) {
        try {
            return Optional.of(Permission.valueOf(name.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Override
    public boolean has(JdaSender sender, String permission) {
        if (!(sender instanceof GuildSender guild)) {
            return false;
        }
        Optional<Permission> discord = parse(permission);
        if (discord.isEmpty()) {
            return false;
        }
        return guild.channel() instanceof GuildChannel channel
                ? guild.member().hasPermission(channel, discord.get())
                : guild.member().hasPermission(discord.get());
    }
}
