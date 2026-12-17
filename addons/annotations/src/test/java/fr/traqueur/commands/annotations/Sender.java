package fr.traqueur.commands.annotations;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/** A sender of the test platform: a player or the console. */
class Sender {

    private final String name;
    private final Set<String> permissions;
    final List<String> received = new CopyOnWriteArrayList<>();

    Sender(String name, Set<String> permissions) {
        this.name = name;
        this.permissions = permissions;
    }

    String name() {
        return name;
    }

    boolean hasPermission(String permission) {
        return permissions.contains(permission);
    }

    static final class Player extends Sender {
        Player(String name, String... permissions) {
            super(name, Set.of(permissions));
        }
    }

    static final class Console extends Sender {
        Console() {
            super("console", Set.of());
        }

        @Override
        boolean hasPermission(String permission) {
            return true;
        }
    }
}
