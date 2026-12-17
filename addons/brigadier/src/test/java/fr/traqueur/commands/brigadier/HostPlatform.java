package fr.traqueur.commands.brigadier;

import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;

import java.util.concurrent.ExecutorService;

/** A platform on the Brigadier host, which provides the bridge as a real platform does: by class name. */
final class HostPlatform implements Platform<Sender> {

    private final BrigadierHost host;
    private final ExecutorService pool;
    private final boolean bridged;

    HostPlatform(BrigadierHost host, ExecutorService pool) {
        this(host, pool, true);
    }

    HostPlatform(BrigadierHost host, ExecutorService pool, boolean bridged) {
        this.host = host;
        this.pool = pool;
        this.bridged = bridged;
    }

    @Override
    public String name() {
        return "brigadier-host";
    }

    @Override
    public Class<Sender> senderType() {
        return Sender.class;
    }

    @Override
    public SenderAccess<Sender> senders() {
        return Sender::hasPermission;
    }

    @Override
    public MessageSink<Sender> messages() {
        return (sender, message) -> sender.receive(message.plainText());
    }

    /** The addon replaces it: registering through it is a mistake of the test. */
    @Override
    public CommandRegistrar<Sender> registrar() {
        return (root, dispatcher) -> {
            throw new AssertionError("The command map registrar must not be used with the Brigadier addon");
        };
    }

    @Override
    public ExecutionScheduler scheduler() {
        return ExecutionScheduler.of(pool);
    }

    @Override
    public PlatformLogger logger() {
        return new PlatformLogger() {
            @Override
            public void warn(String message) {
            }

            @Override
            public void error(String message, Throwable cause) {
            }
        };
    }

    @Override
    public Capabilities capabilities() {
        return bridged
                ? Capabilities.builder().provide("fr.traqueur.commands.brigadier.BrigadierBridge", () -> host).build()
                : Capabilities.builder().build();
    }
}
