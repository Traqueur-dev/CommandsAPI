package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.spi.SenderAccess;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

/** What the library asks about a Bukkit sender. */
public final class BukkitSenders implements SenderAccess<CommandSender> {

    /** Creates the access. */
    public BukkitSenders() {
    }

    @Override
    public boolean hasPermission(CommandSender sender, String permission) {
        return sender.hasPermission(permission);
    }

    /** The language the player set in the client, such as {@code fr_fr}; the root locale for the others. */
    @Override
    public Locale locale(CommandSender sender) {
        if (sender instanceof Player player) {
            String tag = player.getLocale();
            if (tag != null && !tag.isBlank()) {
                return Locale.forLanguageTag(tag.replace('_', '-'));
            }
        }
        return Locale.ROOT;
    }

    @Override
    public String typeName(Class<?> type) {
        if (Player.class.isAssignableFrom(type)) {
            return "player";
        }
        if (ConsoleCommandSender.class.isAssignableFrom(type)) {
            return "console";
        }
        if (BlockCommandSender.class.isAssignableFrom(type)) {
            return "command block";
        }
        return SenderAccess.super.typeName(type);
    }
}
