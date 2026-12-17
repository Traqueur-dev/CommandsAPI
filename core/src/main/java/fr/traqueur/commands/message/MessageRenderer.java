package fr.traqueur.commands.message;

import java.util.Map;

/**
 * Turns a template and the values of its placeholders into a message ready to send.
 *
 * @param <S> the type of the sender
 */
@FunctionalInterface
public interface MessageRenderer<S> {

    /**
     * Returns the renderer of plain text: each {@code {name}} is replaced by its value, and an unknown
     * placeholder is left as it is.
     *
     * @param <S> the type of the sender
     * @return the renderer
     */
    static <S> MessageRenderer<S> plain() {
        return (sender, template, values) -> RenderedMessage.text(fill(template, values));
    }

    /**
     * Replaces each {@code {name}} of a template by its value; an unknown placeholder is left as it is.
     *
     * @param template the template
     * @param values   the values by name
     * @return the filled text
     */
    static String fill(String template, Map<String, String> values) {
        StringBuilder out = new StringBuilder(template.length());
        int index = 0;
        while (index < template.length()) {
            int open = template.indexOf('{', index);
            int close = open < 0 ? -1 : template.indexOf('}', open + 1);
            if (close < 0) {
                out.append(template, index, template.length());
                break;
            }
            String value = values.get(template.substring(open + 1, close));
            out.append(template, index, open).append(value != null ? value : template.substring(open, close + 1));
            index = close + 1;
        }
        return out.toString();
    }

    /**
     * Renders a message.
     *
     * @param sender   the sender who receives it
     * @param template the text of the message
     * @param values   the values of its placeholders
     * @return the message ready to send
     */
    RenderedMessage render(S sender, String template, Map<String, String> values);
}
