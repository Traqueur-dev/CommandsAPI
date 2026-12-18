package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.PlatformLogger;
import org.bukkit.plugin.Plugin;

/**
 * Offers the capabilities of the addons on Paper only: the Brigadier bridge of addon-brigadier and the audiences
 * of addon-adventure. They are compiled against the Paper API and the addons, which a Spigot server does not have:
 * each is loaded by name, when a manager asks for it.
 */
public final class PaperBridges {

    /** The capability, by name: the addon is not a dependency of the platform. */
    static final String CAPABILITY = "fr.traqueur.commands.brigadier.BrigadierBridge";
    static final String BRIDGE = "fr.traqueur.commands.bukkit.internal.paper.PaperBrigadierBridge";
    static final String AUDIENCES = "fr.traqueur.commands.adventure.AudienceProvider";
    static final String AUDIENCES_PROVIDER = "fr.traqueur.commands.bukkit.internal.paper.PaperAudiences";
    static final String PAPER_COMMANDS = "io.papermc.paper.command.brigadier.Commands";

    private PaperBridges() {
    }

    /**
     * Returns the capabilities of the platform: the Brigadier bridge and the audiences on Paper, nothing elsewhere.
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
        return Capabilities.builder()
                .provide(CAPABILITY, () -> create(BRIDGE, new Class<?>[]{Plugin.class, PlatformLogger.class, Runnable.class},
                        plugin, logger, refresher))
                .provide(AUDIENCES, () -> create(AUDIENCES_PROVIDER, new Class<?>[0]))
                .build();
    }

    private static Object create(String className, Class<?>[] types, Object... arguments) {
        try {
            Class<?> type = Class.forName(className, true, PaperBridges.class.getClassLoader());
            return type.getMethod("create", types).invoke(null, arguments);
        } catch (ReflectiveOperationException | LinkageError e) {
            throw new IllegalStateException("Cannot create " + className, e);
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
