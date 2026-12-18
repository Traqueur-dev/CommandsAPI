package fr.traqueur.commands.jda.internal;

import net.dv8tion.jda.api.interactions.Interaction;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;

/** Answers an interaction, or follows up on it once answered or deferred. */
public final class Replies {

    private Replies() {
    }

    /**
     * Sends a message in answer to an interaction.
     *
     * @param interaction the interaction
     * @param message     the message
     * @param ephemeral   whether only the sender sees it; a follow-up of a deferred answer keeps the visibility of
     *                    the deferral
     * @throws IllegalStateException if the interaction takes no reply
     */
    public static void send(Interaction interaction, MessageCreateData message, boolean ephemeral) {
        if (!(interaction instanceof IReplyCallback callback)) {
            throw new IllegalStateException("A " + interaction.getType() + " interaction takes no reply");
        }
        if (callback.isAcknowledged()) {
            callback.getHook().sendMessage(message).setEphemeral(ephemeral).queue();
        } else {
            callback.reply(message).setEphemeral(ephemeral).queue();
        }
    }
}
