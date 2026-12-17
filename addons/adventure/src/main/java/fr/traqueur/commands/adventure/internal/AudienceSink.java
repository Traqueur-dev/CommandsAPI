package fr.traqueur.commands.adventure.internal;

import fr.traqueur.commands.adventure.AudienceProvider;
import fr.traqueur.commands.adventure.ComponentMessage;
import fr.traqueur.commands.message.RenderedMessage;
import fr.traqueur.commands.spi.MessageSink;

/**
 * Sends a component to the sender's audience, and any other message through the platform's sink.
 *
 * @param <S> the type of the sender
 */
public final class AudienceSink<S> implements MessageSink<S> {

    private final AudienceProvider<S> audiences;
    private final MessageSink<S> fallback;

    /**
     * Creates the sink.
     *
     * @param audiences the audiences of the platform
     * @param fallback  the sink of the platform
     */
    public AudienceSink(AudienceProvider<S> audiences, MessageSink<S> fallback) {
        this.audiences = audiences;
        this.fallback = fallback;
    }

    @Override
    public void send(S sender, RenderedMessage message) {
        if (message instanceof ComponentMessage component) {
            audiences.audience(sender).sendMessage(component.component());
        } else {
            fallback.send(sender, message);
        }
    }
}
