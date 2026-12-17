package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.PlatformLogger;
import org.bukkit.plugin.Plugin;

/**
 * Offers the Paper bridge of addon-brigadier as a capability, on Paper only. The bridge is compiled against the
 * Paper API and the addon, neither of which a Spigot server has: it is loaded by name, when a manager asks for it.
 */
public final class PaperBridges {

    /** The capability, by name: the addon is not a dependency of the platform. */
    static final String CAPABILITY = "fr.traqueur.commands.brigadier.BrigadierBridge";
    static final String BRIDGE = "fr.traqueur.commands.bukkit.internal.paper.PaperBrigadierBridge";
    static final String PAPER_COMMANDS = "io.papermc.paper.command.brigadier.Commands";

    private PaperBridges() {
    }

    /**
     * Returns the capabilities of the platform: the Brigadier bridge on Paper, nothing elsewhere.
     *
     * @param plugin    the plugin that owns the commands
     * @param logger    where the warnings go
     * @param refresher sends the command tree again to the players
     * @return the capabilities
     */
    public static Capabilities capabilities(Plugin plugin, PlatformLogger logger, Runnable refresher) {
        if (!isPresent(PAPER_COMMANDS, plugin)) {
            return Capabilities.none();
        }
        return Capabilities.builder().provide(CAPABILITY, () -> create(plugin, logger, refresher)).build();
    }

    private static Object create(Plugin plugin, PlatformLogger logger, Runnable refresher) {
        try {
            Class<?> bridge = Class.forName(BRIDGE, true, PaperBridges.class.getClassLoader());
            return bridge.getMethod("create", Plugin.class, PlatformLogger.class, Runnable.class)
                    .invoke(null, plugin, logger, refresher);
        } catch (ReflectiveOperationException | LinkageError e) {
            throw new IllegalStateException("Cannot create the Paper Brigadier bridge", e);
        }
    }

    private static boolean isPresent(String name, Plugin plugin) {
        try {
            Class.forName(name, false, plugin.getClass().getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
