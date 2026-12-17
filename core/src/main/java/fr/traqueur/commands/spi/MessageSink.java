package fr.traqueur.commands.spi;

import fr.traqueur.commands.message.RenderedMessage;

/**
 * Sends a message to a sender.
 *
 * @param <S> the type of the sender
 */
@FunctionalInterface
public interface MessageSink<S> {

    /**
     * Sends a message. A sink that cannot send a richer form sends {@link RenderedMessage#plainText()}.
     *
     * @param sender  the sender
     * @param message the message
     */
    void send(S sender, RenderedMessage message);
}
