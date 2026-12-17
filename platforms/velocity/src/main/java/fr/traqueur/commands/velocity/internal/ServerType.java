package fr.traqueur.commands.velocity.internal;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.suggestion.Suggestion;
import fr.traqueur.commands.velocity.VelocityMessageKeys;

import java.util.List;

/** A backend server registered on the proxy, by name. */
public final class ServerType implements ArgumentType<CommandSource, RegisteredServer> {

    private final ProxyServer server;

    /**
     * Creates the type.
     *
     * @param server the proxy
     */
    public ServerType(ProxyServer server) {
        this.server = server;
    }

    @Override
    public Class<RegisteredServer> valueType() {
        return RegisteredServer.class;
    }

    @Override
    public ParseResult<RegisteredServer> parse(CommandSource sender, String input) {
        return server.getServer(input)
                .map(ParseResult::success)
                .orElseGet(() -> ParseResult.failure(VelocityMessageKeys.SERVER_NOT_FOUND, input));
    }

    @Override
    public List<Suggestion> suggest(CommandSource sender, String input) {
        return server.getAllServers().stream()
                .map(registered -> Suggestion.of(registered.getServerInfo().getName()))
                .toList();
    }
}
