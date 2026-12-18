package fr.traqueur.commands.adventure;

import net.kyori.adventure.audience.Audience;

/**
 * The capability a platform provides so that addon-adventure sends components: the audience of a sender. Paper
 * and Velocity provide it, as their senders are audiences.
 *
 * @param <S> the type of the sender
 */
@FunctionalInterface
public interface AudienceProvider<S> {

    /**
     * Returns the audience of a sender.
     *
     * @param sender the sender
     * @return its audience
     */
    Audience audience(S sender);
}
