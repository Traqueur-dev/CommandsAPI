package fr.traqueur.commands.velocity.internal;

import com.velocitypowered.api.command.CommandManager;
import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.PlatformLogger;

/**
 * Offers the capabilities of the addons: the Brigadier bridge of addon-brigadier and the audiences of
 * addon-adventure. Their classes are compiled against the addons, which are not dependencies of the platform:
 * each is loaded by name, when a manager asks for it.
 */
public final class AddonBridges {

    static final String BRIGADIER = "fr.traqueur.commands.brigadier.BrigadierBridge";
    static final String BRIGADIER_BRIDGE = "fr.traqueur.commands.velocity.internal.brigadier.VelocityBrigadierBridge";
    static final String AUDIENCES = "fr.traqueur.commands.adventure.AudienceProvider";
    static final String AUDIENCES_PROVIDER = "fr.traqueur.commands.velocity.internal.adventure.VelocityAudiences";

    private AddonBridges() {
    }

    /**
     * Returns the capabilities of the platform.
     *
     * @param plugin   the plugin instance
     * @param commands the proxy's command manager
     * @param logger   where the warnings go
     * @return the capabilities
     */
    public static Capabilities capabilities(Object plugin, CommandManager commands, PlatformLogger logger) {
        return Capabilities.builder()
                .provide(BRIGADIER, () -> create(BRIGADIER_BRIDGE, new Class<?>[]{Object.class, CommandManager.class,
                        PlatformLogger.class}, plugin, commands, logger))
                .provide(AUDIENCES, () -> create(AUDIENCES_PROVIDER, new Class<?>[0]))
                .build();
    }

    private static Object create(String className, Class<?>[] types, Object... arguments) {
        try {
            Class<?> type = Class.forName(className, true, AddonBridges.class.getClassLoader());
            return type.getMethod("create", types).invoke(null, arguments);
        } catch (ReflectiveOperationException | LinkageError e) {
            throw new IllegalStateException("Cannot create " + className, e);
        }
    }
}
