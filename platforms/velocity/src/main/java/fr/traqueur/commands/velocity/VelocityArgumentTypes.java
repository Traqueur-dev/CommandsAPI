package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.velocity.internal.PlayerType;
import fr.traqueur.commands.velocity.internal.ServerType;

/**
 * The argument types of the Velocity platform. The platform registers them for {@link Player} and
 * {@link RegisteredServer}, so a parameter of one of these classes needs no type.
 */
public final class VelocityArgumentTypes {

    private VelocityArgumentTypes() {
    }

    /**
     * A player connected to the proxy, by name, ignoring case.
     *
     * @param proxy the proxy
     * @return the type, failing with {@link VelocityMessageKeys#PLAYER_NOT_FOUND}
     */
    public static ArgumentType<CommandSource, Player> player(ProxyServer proxy) {
        return new PlayerType(proxy);
    }

    /**
     * A backend server registered on the proxy, by name.
     *
     * @param proxy the proxy
     * @return the type, failing with {@link VelocityMessageKeys#SERVER_NOT_FOUND}
     */
    public static ArgumentType<CommandSource, RegisteredServer> server(ProxyServer proxy) {
        return new ServerType(proxy);
    }
}
