package fr.traqueur.commands.velocity.internal;

import com.velocitypowered.api.command.CommandManager;
import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.PlatformLogger;

/**
 * Offers the Velocity bridge of addon-brigadier as a capability. The bridge is compiled against the addon, which
 * is not a dependency of the platform: it is loaded by name, when a manager asks for it.
 */
public final class BrigadierBridges {

    static final String CAPABILITY = "fr.traqueur.commands.brigadier.BrigadierBridge";
    static final String BRIDGE = "fr.traqueur.commands.velocity.internal.brigadier.VelocityBrigadierBridge";

    private BrigadierBridges() {
    }

    /**
     * Returns the capabilities of the platform: the Brigadier bridge.
     *
     * @param plugin   the plugin instance
     * @param commands the proxy's command manager
     * @param logger   where the warnings go
     * @return the capabilities
     */
    public static Capabilities capabilities(Object plugin, CommandManager commands, PlatformLogger logger) {
        return Capabilities.builder().provide(CAPABILITY, () -> create(plugin, commands, logger)).build();
    }

    private static Object create(Object plugin, CommandManager commands, PlatformLogger logger) {
        try {
            Class<?> bridge = Class.forName(BRIDGE, true, BrigadierBridges.class.getClassLoader());
            return bridge.getMethod("create", Object.class, CommandManager.class, PlatformLogger.class)
                    .invoke(null, plugin, commands, logger);
        } catch (ReflectiveOperationException | LinkageError e) {
            throw new IllegalStateException("Cannot create the Velocity Brigadier bridge", e);
        }
    }
}
