package fr.traqueur.commands.brigadier;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/** A sender of the test host, which keeps the messages it receives. */
class Sender {

    private final Set<String> permissions;
    private final List<String> received = new CopyOnWriteArrayList<>();

    Sender(Set<String> permissions) {
        this.permissions = permissions;
    }

    boolean hasPermission(String permission) {
        return permissions.contains(permission);
    }

    void receive(String message) {
        received.add(message);
    }

    List<String> received() {
        return List.copyOf(received);
    }

    static final class Player extends Sender {
        Player(String... permissions) {
            super(Set.of(permissions));
        }
    }

    static final class Console extends Sender {
        Console() {
            super(Set.of());
        }

        @Override
        boolean hasPermission(String permission) {
            return true;
        }
    }
}
