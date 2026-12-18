package fr.traqueur.commands.bukkit.internal.paper;

import fr.traqueur.commands.adventure.AudienceProvider;
import net.kyori.adventure.audience.Audience;
import org.bukkit.command.CommandSender;

/** The audiences of addon-adventure on Paper: a command sender is an audience. */
public final class PaperAudiences implements AudienceProvider<CommandSender> {

    private PaperAudiences() {
    }

    /**
     * Creates the provider. Called by reflection, by the platform.
     *
     * @return the provider
     */
    public static PaperAudiences create() {
        return new PaperAudiences();
    }

    @Override
    public Audience audience(CommandSender sender) {
        return sender;
    }
}
