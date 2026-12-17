package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.CommandSource;
import fr.traqueur.commands.CommandManagerBuilder;
import fr.traqueur.commands.brigadier.Brigadier;
import fr.traqueur.commands.brigadier.MessageMode;

/**
 * The platform suite with addon-brigadier in {@link MessageMode#LIBRARY}: the commands are Brigadier commands of
 * the proxy, and the library answers as without the addon.
 */
class VelocityBrigadierTckTest extends VelocityPlatformTckTest {

    @Override
    protected CommandManagerBuilder<CommandSource> configure(CommandManagerBuilder<CommandSource> builder) {
        return builder.install(Brigadier.addon(MessageMode.LIBRARY));
    }
}
