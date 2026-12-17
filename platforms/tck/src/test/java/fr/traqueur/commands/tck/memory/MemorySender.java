package fr.traqueur.commands.tck.memory;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/** A sender of the in-memory host. */
public sealed class MemorySender permits MemorySender.Player, MemorySender.Console {

    private final String name;
    private final Set<String> permissions;
    private final List<String> received = new CopyOnWriteArrayList<>();

    MemorySender(String name, Set<String> permissions) {
        this.name = name;
        this.permissions = Set.copyOf(permissions);
    }

    public String name() {
        return name;
    }

    public boolean hasPermission(String permission) {
        return this instanceof Console || permissions.contains(permission);
    }

    public void receive(String message) {
        received.add(message);
    }

    public List<String> received() {
        return List.copyOf(received);
    }

    /** A player. */
    public static final class Player extends MemorySender {
        public Player(String name, Set<String> permissions) {
            super(name, permissions);
        }
    }

    /** The console, with every permission. */
    public static final class Console extends MemorySender {
        public Console() {
            super("console", Set.of());
        }
    }
}
