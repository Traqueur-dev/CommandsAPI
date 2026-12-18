package fr.traqueur.commands.jda;

import net.dv8tion.jda.api.interactions.Interaction;

import java.util.Objects;

/**
 * A command run outside of a guild, such as in the direct messages of the bot.
 *
 * @param interaction the interaction Discord sent
 * @param ephemeral   whether the replies of {@link #reply(String)} are shown to the sender only
 */
public record PrivateSender(Interaction interaction, boolean ephemeral) implements JdaSender {

    /**
     * Creates the sender.
     *
     * @param interaction the interaction
     * @param ephemeral   whether the replies are ephemeral
     */
    public PrivateSender {
        Objects.requireNonNull(interaction, "interaction");
    }
}
