package fr.traqueur.commands.spi;

import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.message.MessageRenderer;
import fr.traqueur.commands.message.MessageSource;

import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * What an addon may change while the manager is built.
 *
 * @param <S> the type of the sender
 */
public interface InstallContext<S> {

    /**
     * Returns the platform of the manager.
     *
     * @return the platform
     */
    Platform<S> platform();

    /**
     * Returns a capability of the platform.
     *
     * @param type the interface of the capability
     * @param <C>  the type of the capability
     * @return the capability, or empty if the platform does not provide it
     */
    default <C> Optional<C> capability(Class<C> type) {
        return platform().capabilities().get(type);
    }

    /**
     * Returns the argument types of the manager, to add the addon's own.
     *
     * @return the registry
     */
    ArgumentTypeRegistry<S> argumentTypes();

    /**
     * Replaces the registrar, for instance to register commands with Brigadier instead of a command map.
     *
     * @param replacement receives the current registrar and returns the new one
     */
    void registrar(UnaryOperator<CommandRegistrar<S>> replacement);

    /**
     * Replaces the renderer of messages, for instance to render Adventure components.
     *
     * @param renderer the renderer
     */
    void renderer(MessageRenderer<S> renderer);

    /**
     * Replaces the sink of messages, for instance to send a rendered component to the sender's audience. The
     * replacement usually hands the messages it does not know to the current sink.
     *
     * @param replacement receives the current sink and returns the new one
     */
    void sink(UnaryOperator<MessageSink<S>> replacement);

    /**
     * Adds the texts of the addon's messages, asked after the plugin's texts and before the core's.
     *
     * @param source the texts
     */
    void messages(MessageSource source);
}
