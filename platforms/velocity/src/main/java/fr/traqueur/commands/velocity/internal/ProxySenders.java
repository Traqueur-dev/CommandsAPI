package fr.traqueur.commands.velocity.internal;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ConsoleCommandSource;
import com.velocitypowered.api.proxy.Player;
import fr.traqueur.commands.spi.SenderAccess;

import java.util.Locale;

/** What the library asks about a Velocity command source. */
public final class ProxySenders implements SenderAccess<CommandSource> {

    /** Creates the access. */
    public ProxySenders() {
    }

    @Override
    public boolean hasPermission(CommandSource sender, String permission) {
        return sender.hasPermission(permission);
    }

    /** The language the player set in the client; the root locale for the console. */
    @Override
    public Locale locale(CommandSource sender) {
        if (sender instanceof Player player && player.getEffectiveLocale() != null) {
            return player.getEffectiveLocale();
        }
        return Locale.ROOT;
    }

    @Override
    public String typeName(Class<?> type) {
        if (Player.class.isAssignableFrom(type)) {
            return "player";
        }
        if (ConsoleCommandSource.class.isAssignableFrom(type)) {
            return "console";
        }
        return SenderAccess.super.typeName(type);
    }
}
