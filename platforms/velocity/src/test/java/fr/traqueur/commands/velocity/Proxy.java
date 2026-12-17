package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.Command;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.RawCommand;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.scheduler.ScheduledTask;
import com.velocitypowered.api.scheduler.Scheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A proxy for the tests: its command manager is {@link ProxyCommands}, its scheduler a single thread. The rest of
 * {@link ProxyServer} is a Mockito mock, as no mock proxy exists for Velocity.
 */
final class Proxy {

    final Object plugin = new Object();
    final ProxyCommands commands = new ProxyCommands();
    final ProxyServer server = mock(ProxyServer.class);
    final ExecutorService pool = Executors.newSingleThreadExecutor();
    final Logger logger = LoggerFactory.getLogger("TestPlugin");

    Proxy() {
        when(server.getCommandManager()).thenReturn(commands);
        Scheduler scheduler = mock(Scheduler.class);
        when(server.getScheduler()).thenReturn(scheduler);
        when(scheduler.buildTask(eq(plugin), any(Runnable.class))).thenAnswer(call -> {
            Runnable task = call.getArgument(1);
            Scheduler.TaskBuilder builder = mock(Scheduler.TaskBuilder.class, RETURNS_SELF);
            when(builder.schedule()).thenAnswer(ignored -> {
                pool.execute(task);
                return mock(ScheduledTask.class);
            });
            return builder;
        });
    }

    VelocityPlatform platform() {
        return new VelocityPlatform(plugin, server, logger);
    }

    void execute(CommandSource source, String line) {
        commands.executeAsync(source, line).join();
    }

    /** Registers a command of another plugin under a label. */
    List<String> suggest(CommandSource source, String line) {
        return commands.offerSuggestions(source, line).join();
    }

    Command registerForeign(String label) {
        RawCommand command = invocation -> {
        };
        commands.register(commands.metaBuilder(label).plugin(new Object()).build(), command);
        return command;
    }

    void awaitAsync() {
        try {
            pool.submit(() -> {
            }).get();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
