package fr.traqueur.commands.adventure.internal;

import fr.traqueur.commands.adventure.ComponentMessage;
import fr.traqueur.commands.message.MessageRenderer;
import fr.traqueur.commands.message.RenderedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Renders a template written in MiniMessage. The values are escaped first: what a sender typed is text, never tags.
 *
 * @param <S> the type of the sender
 */
public final class MiniMessageRenderer<S> implements MessageRenderer<S> {

    private final MiniMessage miniMessage;

    /**
     * Creates the renderer.
     *
     * @param miniMessage the parser
     */
    public MiniMessageRenderer(MiniMessage miniMessage) {
        this.miniMessage = miniMessage;
    }

    @Override
    public RenderedMessage render(S sender, String template, Map<String, String> values) {
        Map<String, String> escaped = new LinkedHashMap<>();
        values.forEach((name, value) -> escaped.put(name, miniMessage.escapeTags(value)));
        Component component = miniMessage.deserialize(MessageRenderer.fill(template, escaped));
        return new ComponentMessage(component, PlainTextComponentSerializer.plainText().serialize(component));
    }
}
