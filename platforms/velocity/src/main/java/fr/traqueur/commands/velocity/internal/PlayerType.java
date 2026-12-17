package fr.traqueur.commands.velocity.internal;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.suggestion.Suggestion;
import fr.traqueur.commands.velocity.VelocityMessageKeys;

import java.util.List;

/** A player connected to the proxy, by name, ignoring case. */
public final class PlayerType implements ArgumentType<CommandSource, Player> {

    private final ProxyServer server;

    /**
     * Creates the type.
     *
     * @param server the proxy
     */
    public PlayerType(ProxyServer server) {
        this.server = server;
    }

    @Override
    public Class<Player> valueType() {
        return Player.class;
    }

    @Override
    public ParseResult<Player> parse(CommandSource sender, String input) {
        return server.getPlayer(input)
                .map(ParseResult::success)
                .orElseGet(() -> ParseResult.failure(VelocityMessageKeys.PLAYER_NOT_FOUND, input));
    }

    @Override
    public List<Suggestion> suggest(CommandSource sender, String input) {
        return server.getAllPlayers().stream().map(player -> Suggestion.of(player.getUsername())).toList();
    }
}
