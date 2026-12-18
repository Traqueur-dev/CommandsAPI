package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.CommandSource;
import fr.traqueur.commands.CommandManagerBuilder;
import fr.traqueur.commands.adventure.Adventure;

/** The platform suite with addon-adventure: the messages reach the command sources as components. */
class VelocityAdventureTckTest extends VelocityPlatformTckTest {

    @Override
    protected CommandManagerBuilder<CommandSource> configure(CommandManagerBuilder<CommandSource> builder) {
        return builder.install(Adventure.miniMessage());
    }
}
