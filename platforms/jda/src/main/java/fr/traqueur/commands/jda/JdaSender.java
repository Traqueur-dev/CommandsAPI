package fr.traqueur.commands.jda;

import fr.traqueur.commands.jda.internal.Replies;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.interactions.Interaction;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;

import java.util.Objects;

/**
 * The sender of a slash command: the user who ran it, through the interaction Discord sent.
 *
 * <p>A command run in a guild has a {@link GuildSender}, with the member and the guild; anywhere else, such as in
 * the direct messages of the bot, a {@link PrivateSender}. A command restricted to guilds declares
 * {@code senderType(GuildSender.class)}: Discord then shows it in guilds only.</p>
 */
public sealed interface JdaSender permits GuildSender, PrivateSender {

    /**
     * Creates the sender of an interaction.
     *
     * @param interaction the interaction
     * @param ephemeral   whether the replies of {@link #reply(String)} are shown to the sender only
     * @return a {@link GuildSender} if the interaction comes from a member of a guild, a {@link PrivateSender}
     * otherwise
     */
    static JdaSender of(Interaction interaction, boolean ephemeral) {
        Objects.requireNonNull(interaction, "interaction");
        return interaction.getMember() != null
                ? new GuildSender(interaction, ephemeral)
                : new PrivateSender(interaction, ephemeral);
    }

    /**
     * Returns the interaction Discord sent: the slash command, or the completion of one of its options.
     *
     * @return the interaction
     */
    Interaction interaction();

    /**
     * Tells whether the replies of {@link #reply(String)} are shown to the sender only. It is the
     * {@link Discord#EPHEMERAL} value of the command.
     *
     * @return {@code true} if the replies are ephemeral
     */
    boolean ephemeral();

    /**
     * Returns the user who ran the command.
     *
     * @return the user
     */
    default User user() {
        return interaction().getUser();
    }

    /**
     * Returns the channel the command was run in.
     *
     * @return the channel
     */
    default Channel channel() {
        return interaction().getChannel();
    }

    /**
     * Replies to the command with a text. The first reply answers the interaction; the next ones, or a reply to
     * an asynchronous command, which the platform has already deferred, are follow-up messages.
     *
     * @param text the text
     * @throws IllegalStateException if the interaction cannot be replied to, as the completion of an option
     */
    default void reply(String text) {
        reply(MessageCreateData.fromContent(text));
    }

    /**
     * Replies to the command with a message, as {@link #reply(String)} does.
     *
     * @param message the message, built with {@link net.dv8tion.jda.api.utils.messages.MessageCreateBuilder}
     * @throws IllegalStateException if the interaction cannot be replied to, as the completion of an option
     */
    default void reply(MessageCreateData message) {
        Replies.send(interaction(), message, ephemeral());
    }
}
