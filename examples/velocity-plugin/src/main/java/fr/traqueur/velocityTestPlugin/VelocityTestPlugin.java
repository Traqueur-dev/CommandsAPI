package fr.traqueur.velocityTestPlugin;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.brigadier.Brigadier;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.message.MessageKey;
import fr.traqueur.commands.message.MessageSource;
import fr.traqueur.commands.velocity.VelocityCommands;
import fr.traqueur.commands.velocity.VelocityRequirements;
import net.kyori.adventure.text.Component;
import org.slf4j.Logger;

import java.util.Map;

@Plugin(id = "velocity-test-plugin", name = "velocity-test-plugin", version = BuildConstants.VERSION,
        authors = {"Traqueur_"})
public class VelocityTestPlugin {

    private static final MessageKey ALREADY_IN_LOBBY = MessageKey.of("example.already-in-lobby");

    private final ProxyServer proxy;
    private final Logger logger;
    private CommandManager<CommandSource> commands;

    @Inject
    public VelocityTestPlugin(ProxyServer proxy, Logger logger) {
        this.proxy = proxy;
        this.logger = logger;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        // The plugin's texts come before those of the library, and may replace them. With addon-brigadier, the
        // commands are Brigadier commands: the clients check the typed arguments and hide what they cannot use.
        commands = VelocityCommands.builder(this, proxy, logger)
                .install(Brigadier.addon())
                .messages(MessageSource.of(Map.of(ALREADY_IN_LOBBY.id(), "&eYou are already in the lobby.")))
                .build();

        // The class style: SendCommand declares its parameters as fields
        commands.register(new SendCommand());

        // The builder style
        commands.register(Command.<CommandSource>named("hub")
                .aliases("lobby")
                .description("Goes back to the lobby")
                .senderType(Player.class)
                .requires(VelocityRequirements.onServer("lobby").negate(ALREADY_IN_LOBBY.message()))
                .executes(context -> proxy.getServer("lobby").ifPresent(lobby ->
                        ((Player) context.sender()).createConnectionRequest(lobby).fireAndForget()))
                .build());

        Parameter<String> text = Parameter.required("message", String.class).asGreedy();
        commands.register(Command.<CommandSource>named("broadcast")
                .permission("example.broadcast")
                .argument(text)
                .executes(context -> proxy.sendMessage(Component.text(context.get(text))))
                .build());

        logger.info("{} commands registered", commands.commands().size());
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        commands.unregisterAll();
    }
}
