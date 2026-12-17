package fr.traqueur.commands.velocity.internal.adventure;

import com.velocitypowered.api.command.CommandSource;
import fr.traqueur.commands.adventure.AudienceProvider;
import net.kyori.adventure.audience.Audience;

/** The audiences of addon-adventure on Velocity: a command source is an audience. */
public final class VelocityAudiences implements AudienceProvider<CommandSource> {

    private VelocityAudiences() {
    }

    /**
     * Creates the provider. Called by reflection, by the platform.
     *
     * @return the provider
     */
    public static VelocityAudiences create() {
        return new VelocityAudiences();
    }

    @Override
    public Audience audience(CommandSource sender) {
        return sender;
    }
}
