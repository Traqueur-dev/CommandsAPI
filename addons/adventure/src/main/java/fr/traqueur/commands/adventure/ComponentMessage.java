package fr.traqueur.commands.adventure;

import fr.traqueur.commands.message.RenderedMessage;
import net.kyori.adventure.text.Component;

import java.util.Objects;

/**
 * A message rendered as a component, with its plain text for the senders that only read text.
 *
 * @param component the component
 * @param plainText the text of the component, without its styles
 */
public record ComponentMessage(Component component, String plainText) implements RenderedMessage {

    /**
     * Creates a message.
     *
     * @param component the component
     * @param plainText the text of the component, without its styles
     */
    public ComponentMessage {
        Objects.requireNonNull(component, "component");
        Objects.requireNonNull(plainText, "plainText");
    }
}
