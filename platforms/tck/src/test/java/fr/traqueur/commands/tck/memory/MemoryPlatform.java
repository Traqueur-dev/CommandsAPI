package fr.traqueur.commands.tck.memory;

import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;

import java.util.concurrent.ExecutorService;

/** A platform on the in-memory host, with a pool for asynchronous commands. */
public final class MemoryPlatform implements Platform<MemorySender> {

    private final MemoryHost host;
    private final ExecutorService pool;
    private final MemoryRegistrar registrar;

    public MemoryPlatform(MemoryHost host, ExecutorService pool) {
        this.host = host;
        this.pool = pool;
        this.registrar = new MemoryRegistrar(host);
    }

    @Override
    public String name() {
        return "memory";
    }

    @Override
    public Class<MemorySender> senderType() {
        return MemorySender.class;
    }

    @Override
    public SenderAccess<MemorySender> senders() {
        return MemorySender::hasPermission;
    }

    @Override
    public MessageSink<MemorySender> messages() {
        return (sender, message) -> sender.receive(message.plainText());
    }

    @Override
    public CommandRegistrar<MemorySender> registrar() {
        return registrar;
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

    MemoryHost host() {
        return host;
    }

}
