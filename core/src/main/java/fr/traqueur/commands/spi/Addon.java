package fr.traqueur.commands.spi;

/**
 * Something that extends the manager while it is built: Brigadier registration, Adventure messages. An addon
 * depends on the core only, and asks the platform for what it cannot do alone through
 * {@link InstallContext#capability(Class) capabilities}.
 */
public interface Addon {

    /**
     * Returns the identifier of the addon, used in logs and errors.
     *
     * @return the identifier, such as {@code "brigadier"}
     */
    String id();

    /**
     * Installs the addon, once, while the manager is built.
     *
     * @param context what the addon may change
     * @param <S>     the type of the sender
     */
    <S> void install(InstallContext<S> context);
}
