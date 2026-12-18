package fr.traqueur.commands.spi;

import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.message.MessageSource;

import java.util.Optional;

/**
 * What a platform gives the library: how to reach senders, send messages, register commands with the host
 * and run asynchronous commands. Bukkit, Velocity and JDA implement it, and so can any other host.
 *
 * @param <S> the type of the sender on this platform
 */
public interface Platform<S> {

    /**
     * Returns the name of the platform, used in logs and errors.
     *
     * @return the name, such as {@code "bukkit"}
     */
    String name();

    /**
     * Returns the type of the senders on this platform.
     *
     * @return the type of the sender
     */
    Class<S> senderType();

    /**
     * Returns what the library needs to know about a sender.
     *
     * @return the sender access
     */
    SenderAccess<S> senders();

    /**
     * Returns how messages reach a sender.
     *
     * @return the message sink
     */
    MessageSink<S> messages();

    /**
     * Returns how commands are registered with the host. An addon may replace it.
     *
     * @return the registrar
     */
    CommandRegistrar<S> registrar();

    /**
     * Returns where asynchronous commands run.
     *
     * @return the scheduler
     */
    ExecutionScheduler scheduler();

    /**
     * Returns the logger of the library on this platform.
     *
     * @return the logger
     */
    PlatformLogger logger();

    /**
     * Adds the argument types of the platform, such as players or worlds.
     *
     * @param types the registry of the manager being built
     */
    default void contribute(ArgumentTypeRegistry<S> types) {
    }

    /**
     * Returns the texts of the platform's own messages, such as "player not found", asked after the plugin's
     * and the addons' texts and before the core's.
     *
     * @return the texts, none by default
     */
    default MessageSource texts() {
        return (key, locale) -> Optional.empty();
    }

    /**
     * Returns what the platform can do for the addons, such as a Brigadier bridge.
     *
     * @return the capabilities, none by default
     */
    default Capabilities capabilities() {
        return Capabilities.none();
    }
}
