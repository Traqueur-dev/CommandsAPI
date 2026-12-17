package fr.traqueur.commands.message;

import java.util.Objects;

/**
 * A message ready to send: plain text by default, or a richer form produced by an addon, such as an
 * Adventure component. Every form can be reduced to plain text, for the platforms that only send text.
 */
public interface RenderedMessage {

    /**
     * Returns a message of plain text.
     *
     * @param text the text
     * @return the message
     */
    static RenderedMessage text(String text) {
        return new Text(text);
    }

    /**
     * Returns the message as plain text.
     *
     * @return the text
     */
    String plainText();

    /**
     * A message of plain text.
     *
     * @param plainText the text
     */
    record Text(String plainText) implements RenderedMessage {
        /**
         * Creates the message.
         *
         * @param plainText the text
         */
        public Text {
            Objects.requireNonNull(plainText, "plainText");
        }
    }
}
