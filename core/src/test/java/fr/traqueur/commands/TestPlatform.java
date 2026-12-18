package fr.traqueur.commands;

import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.message.MessageSource;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/** A platform whose senders are names with permissions, and whose host only records registrations. */
public final class TestPlatform implements Platform<TestPlatform.Sender> {

    /** A sender, with the messages it received. */
    public record Sender(String name, Set<String> permissions, Locale locale, List<String> received) {
        public Sender(String name, String... permissions) {
            this(name, Set.of(permissions), Locale.ROOT, new CopyOnWriteArrayList<>());
        }
    }

    public final List<String> registered = new CopyOnWriteArrayList<>();
    public final List<String> warnings = new CopyOnWriteArrayList<>();
    public final List<Throwable> errors = new CopyOnWriteArrayList<>();
    public int refreshes;
    public Capabilities capabilities = Capabilities.none();
    public MessageSource texts = (key, locale) -> Optional.empty();

    @Override
    public String name() {
        return "test";
    }

    @Override
    public Class<Sender> senderType() {
        return Sender.class;
    }

    @Override
    public SenderAccess<Sender> senders() {
        return new SenderAccess<>() {
            @Override
            public boolean hasPermission(Sender sender, String permission) {
                return sender.permissions().contains(permission);
            }

            @Override
            public Locale locale(Sender sender) {
                return sender.locale();
            }
        };
    }

    @Override
    public MessageSink<Sender> messages() {
        return (sender, message) -> sender.received().add(message.plainText());
    }

    @Override
    public CommandRegistrar<Sender> registrar() {
        return new CommandRegistrar<>() {
            @Override
            public Registration register(CommandNode<Sender> root, Dispatcher<Sender> dispatcher) {
                registered.add(root.name());
                return () -> registered.remove(root.name());
            }

            @Override
            public void refresh() {
                refreshes++;
            }
        };
    }

    @Override
    public ExecutionScheduler scheduler() {
        return ExecutionScheduler.callerThread();
    }

    @Override
    public PlatformLogger logger() {
        return new PlatformLogger() {
            @Override
            public void warn(String message) {
                warnings.add(message);
            }

            @Override
            public void error(String message, Throwable cause) {
                errors.add(cause);
            }
        };
    }

    @Override
    public MessageSource texts() {
        return texts;
    }

    @Override
    public Capabilities capabilities() {
        return capabilities;
    }
}
