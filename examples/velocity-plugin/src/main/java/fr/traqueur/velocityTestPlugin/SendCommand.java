package fr.traqueur.velocityTestPlugin;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.command.Parameter;
import net.kyori.adventure.text.Component;

/** {@code /send <player> <server>}: moves a player to another server. */
final class SendCommand extends CommandDefinition<CommandSource> {

    private final Parameter<Player> player = required("player", Player.class);
    private final Parameter<RegisteredServer> server = required("server", RegisteredServer.class);

    SendCommand() {
        super("send");
        description("Moves a player to another server");
        permission("example.send");
    }

    @Override
    protected void execute(CommandContext<CommandSource> context) {
        Player target = context.get(player);
        RegisteredServer destination = context.get(server);
        target.createConnectionRequest(destination).fireAndForget();
        context.sender().sendMessage(Component.text("Sending " + target.getUsername() + " to "
                + destination.getServerInfo().getName()));
    }
}
