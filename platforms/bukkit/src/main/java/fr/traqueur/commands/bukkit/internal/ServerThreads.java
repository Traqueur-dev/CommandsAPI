package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.spi.ExecutionScheduler;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * Runs tasks on the threads of the server: the Bukkit scheduler, or the schedulers of Folia, which has no main
 * thread and refuses the Bukkit one. Folia's API is reached by reflection, as the library compiles against Spigot.
 */
public final class ServerThreads {

    private static final boolean FOLIA = isFolia();

    private final Plugin plugin;

    /**
     * Creates the threads of a plugin.
     *
     * @param plugin the plugin that owns the tasks
     */
    public ServerThreads(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Tells whether the server is Folia.
     *
     * @return {@code true} on Folia
     */
    public static boolean folia() {
        return FOLIA;
    }

    /**
     * Returns the scheduler of the asynchronous commands.
     *
     * @return the scheduler
     */
    public ExecutionScheduler async() {
        if (!FOLIA) {
            return task -> plugin.getServer().getScheduler().runTaskAsynchronously(plugin, task);
        }
        return task -> {
            Server server = plugin.getServer();
            Object scheduler = invoke(server, "getAsyncScheduler");
            invoke(scheduler, "runNow", new Class<?>[]{Plugin.class, Consumer.class}, plugin, (Consumer<Object>) scheduled -> task.run());
        };
    }

    /** Sends the command tree again to the online players, so that their clients suggest the new commands. */
    public void updateCommands() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (FOLIA) {
                Object scheduler = invoke(player, "getScheduler");
                invoke(scheduler, "run", new Class<?>[]{Plugin.class, Consumer.class, Runnable.class},
                        plugin, (Consumer<Object>) scheduled -> player.updateCommands(), null);
            } else {
                player.updateCommands();
            }
        }
    }

    private static Object invoke(Object target, String name) {
        return invoke(target, name, new Class<?>[0]);
    }

    private static Object invoke(Object target, String name, Class<?>[] types, Object... arguments) {
        try {
            Method method = target.getClass().getMethod(name, types);
            method.setAccessible(true);
            return method.invoke(target, arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot call " + name + " on " + target.getClass().getName(), e);
        }
    }

    private static boolean isFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
