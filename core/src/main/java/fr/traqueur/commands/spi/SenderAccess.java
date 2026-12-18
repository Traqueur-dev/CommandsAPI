package fr.traqueur.commands.spi;

import java.util.Locale;

/**
 * What the library needs to know about a sender.
 *
 * @param <S> the type of the sender
 */
@FunctionalInterface
public interface SenderAccess<S> {

    /**
     * Tells whether a sender has a permission.
     *
     * @param sender     the sender
     * @param permission the permission
     * @return {@code true} if the sender has it
     */
    boolean hasPermission(S sender, String permission);

    /**
     * Returns the language of a sender, used to choose the text of messages.
     *
     * @param sender the sender
     * @return the language, {@link Locale#ROOT} by default
     */
    default Locale locale(S sender) {
        return Locale.ROOT;
    }

    /**
     * Returns the name of a type of sender for the sender, used when a command is restricted to it.
     *
     * @param type a type of sender
     * @return the name, the simple name of the class in lower case by default
     */
    default String typeName(Class<?> type) {
        return type.getSimpleName().toLowerCase(Locale.ROOT);
    }
}
