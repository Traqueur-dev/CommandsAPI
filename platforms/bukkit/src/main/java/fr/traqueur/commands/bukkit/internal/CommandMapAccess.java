package fr.traqueur.commands.bukkit.internal;

import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The server's command map, and the part of it the Bukkit API does not expose: the map is a private field of the
 * server on Spigot, and the table of known commands is the only way to take a command out of it.
 */
public final class CommandMapAccess {

    private final CommandMap map;

    /**
     * Wraps a command map.
     *
     * @param map the command map
     */
    public CommandMapAccess(CommandMap map) {
        this.map = Objects.requireNonNull(map, "map");
    }

    /**
     * Finds the command map of a server: {@code getCommandMap()} on Paper, the {@code commandMap} field on Spigot.
     *
     * @param server the server
     * @return the access to its command map
     * @throws IllegalStateException if the server has no command map the library can find
     */
    public static CommandMapAccess of(Server server) {
        try {
            Method getter = server.getClass().getMethod("getCommandMap");
            return new CommandMapAccess((CommandMap) getter.invoke(server));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Not Paper: look for the field.
        }
        for (Class<?> type = server.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField("commandMap");
                field.setAccessible(true);
                return new CommandMapAccess((CommandMap) field.get(server));
            } catch (NoSuchFieldException ignored) {
                // Keep looking up the hierarchy.
            } catch (ReflectiveOperationException | RuntimeException e) {
                throw new IllegalStateException("Cannot read the command map of " + server.getClass().getName(), e);
            }
        }
        throw new IllegalStateException("The server " + server.getClass().getName() + " has no command map");
    }

    /**
     * Returns the command map.
     *
     * @return the command map
     */
    public CommandMap map() {
        return map;
    }

    /**
     * Returns the live table of the commands known to the map, by label: {@code getKnownCommands()} on Paper, the
     * protected {@code knownCommands} field of {@code SimpleCommandMap} on Spigot.
     *
     * @return the table, empty if the map does not have one the library can find
     */
    @SuppressWarnings("unchecked")
    public Optional<Map<String, Command>> knownCommands() {
        try {
            Method getter = map.getClass().getMethod("getKnownCommands");
            return Optional.of((Map<String, Command>) getter.invoke(map));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Not a Paper command map: look for the Spigot field.
        }
        for (Class<?> type = map.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField("knownCommands");
                field.setAccessible(true);
                return Optional.of((Map<String, Command>) field.get(map));
            } catch (NoSuchFieldException ignored) {
                // Keep looking up the hierarchy.
            } catch (ReflectiveOperationException | RuntimeException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /**
     * Takes a command out of the map, under every label it answers to, namespaced forms included.
     * {@link Command#unregister(CommandMap)} alone only marks it as detached: the map keeps running it.
     *
     * @param command the command
     * @return {@code false} if the map has no table of known commands, so the command still answers
     */
    public boolean remove(Command command) {
        Optional<Map<String, Command>> known = knownCommands();
        // By key: on Paper the table is a view over the Brigadier tree, whose value views do not remove.
        known.ifPresent(table -> table.entrySet().stream()
                .filter(entry -> entry.getValue() == command)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(table::remove));
        command.unregister(map);
        return known.isPresent();
    }
}
