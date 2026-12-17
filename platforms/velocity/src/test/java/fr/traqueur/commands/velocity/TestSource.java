package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.permission.Tristate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/** A command source with permissions, which keeps the messages it receives as plain text. */
class TestSource implements CommandSource {

    private final Set<String> permissions;
    private final List<Component> received = new CopyOnWriteArrayList<>();

    TestSource(Set<String> permissions) {
        this.permissions = permissions;
    }

    @Override
    public Tristate getPermissionValue(String permission) {
        return permissions.contains(permission) ? Tristate.TRUE : Tristate.UNDEFINED;
    }

    @Override
    public void sendMessage(Component message) {
        received.add(message);
    }

    List<Component> components() {
        return List.copyOf(received);
    }

    List<String> messages() {
        return received.stream().map(PlainTextComponentSerializer.plainText()::serialize).toList();
    }

    /** A player, for the platform suite: Velocity's players are too large to write by hand. */
    static final class Player extends TestSource {
        Player(Set<String> permissions) {
            super(permissions);
        }
    }

    /** The console, which has every permission. */
    static final class Console extends TestSource {
        Console() {
            super(Set.of());
        }

        @Override
        public Tristate getPermissionValue(String permission) {
            return Tristate.TRUE;
        }
    }
}
