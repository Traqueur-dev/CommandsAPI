package fr.traqueur.commands.internal.message;

import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.message.MessageRenderer;
import fr.traqueur.commands.message.MessageSource;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Sends a message: its text from the source, rendered, then sent by the platform. */
public final class MessageService<S> {

    private final MessageSource source;
    private final MessageRenderer<S> renderer;
    private final MessageSink<S> sink;
    private final SenderAccess<S> senders;
    private final PlatformLogger logger;
    private final Set<String> reportedMissing = ConcurrentHashMap.newKeySet();

    public MessageService(MessageSource source, MessageRenderer<S> renderer, MessageSink<S> sink,
                          SenderAccess<S> senders, PlatformLogger logger) {
        this.source = source;
        this.renderer = renderer;
        this.sink = sink;
        this.senders = senders;
        this.logger = logger;
    }

    public void send(S sender, Message message) {
        String template = source.text(message.key(), senders.locale(sender)).orElseGet(() -> missing(message));
        sink.send(sender, renderer.render(sender, template, message.values()));
    }

    private String missing(Message message) {
        if (reportedMissing.add(message.key().id())) {
            logger.warn("No text for the message '" + message.key().id() + "': give one in the message source");
        }
        return message.key().id();
    }
}
