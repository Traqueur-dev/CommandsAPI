package fr.traqueur.commands;

import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.CommandBuilder;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * The cost of finding and running a command: {@code N} root commands, each with a chain of subcommands up to
 * {@code depth} levels, dispatched as the words a host passes.
 */
@State(Scope.Benchmark)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(2)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
public class CommandLookupBenchmark {

    @Param({"100", "1000", "10000"})
    public int commands;

    @Param({"1", "2", "3"})
    public int depth;

    private Dispatcher<Object> dispatcher;
    private CommandInput[] inputs;

    @Setup(Level.Trial)
    public void setup() {
        CommandManager<Object> manager = CommandManager.builder(new NoPlatform()).build();
        inputs = new CommandInput[commands];
        for (int i = 0; i < commands; i++) {
            List<String> path = new ArrayList<>();
            for (int level = 1; level < depth; level++) {
                path.add("sub" + level);
            }
            manager.register(chain("cmd" + i, path, 0));
            List<String> words = new ArrayList<>(path);
            words.add("42");
            inputs[i] = CommandInput.tokens("cmd" + i, words);
        }
        dispatcher = manager.dispatcher();
    }

    private static CommandNode<Object> chain(String name, List<String> path, int index) {
        CommandBuilder<Object> builder = Command.named(name);
        if (index == path.size()) {
            return builder.argument("value", int.class).executes(context -> {
            }).build();
        }
        return builder.subcommand(chain(path.get(index), path, index + 1)).build();
    }

    @Benchmark
    public Dispatcher.Result dispatch() {
        return dispatcher.dispatch("sender", inputs[ThreadLocalRandom.current().nextInt(commands)]);
    }

    /** A host that keeps nothing: the benchmark measures the core alone. */
    private static final class NoPlatform implements Platform<Object> {

        @Override
        public String name() {
            return "benchmark";
        }

        @Override
        public Class<Object> senderType() {
            return Object.class;
        }

        @Override
        public SenderAccess<Object> senders() {
            return (sender, permission) -> true;
        }

        @Override
        public MessageSink<Object> messages() {
            return (sender, message) -> {
            };
        }

        @Override
        public CommandRegistrar<Object> registrar() {
            return (root, dispatcher) -> () -> {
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
                }

                @Override
                public void error(String message, Throwable cause) {
                }
            };
        }
    }
}
