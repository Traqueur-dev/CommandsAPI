package fr.traqueur.commands.jda;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.interactions.Interaction;

import java.util.Objects;

/**
 * A command run by a member of a guild.
 *
 * @param interaction the interaction Discord sent
 * @param ephemeral   whether the replies of {@link #reply(String)} are shown to the sender only
 */
public record GuildSender(Interaction interaction, boolean ephemeral) implements JdaSender {

    /**
     * Creates the sender.
     *
     * @param interaction the interaction, from a member of a guild
     * @param ephemeral   whether the replies are ephemeral
     * @throws IllegalArgumentException if the interaction does not come from a member
     */
    public GuildSender {
        Objects.requireNonNull(interaction, "interaction");
        if (interaction.getMember() == null) {
            throw new IllegalArgumentException("The interaction does not come from a member of a guild");
        }
    }

    /**
     * Returns the member who ran the command.
     *
     * @return the member
     */
    public Member member() {
        return interaction.getMember();
    }

    /**
     * Returns the guild the command was run in.
     *
     * @return the guild
     */
    public Guild guild() {
        return interaction.getGuild();
    }
}
