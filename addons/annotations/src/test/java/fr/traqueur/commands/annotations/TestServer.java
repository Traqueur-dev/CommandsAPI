package fr.traqueur.commands.annotations;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;
import fr.traqueur.commands.suggestion.Suggestion;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/** A platform in memory: it runs a line through the manager and keeps the errors it logs. */
final class TestServer implements Platform<Sender> {

    final List<Throwable> errors = new CopyOnWriteArrayList<>();
    final CommandManager<Sender> commands = CommandManager.builder(this)
            .messages((key, locale) -> Optional.of(key.id()))
            .build();

    void run(Sender sender, String line) {
        List<String> tokens = Arrays.asList(line.split(" "));
        commands.dispatcher().dispatch(sender, CommandInput.tokens(tokens.getFirst(), tokens.subList(1, tokens.size())));
    }

    List<String> suggest(Sender sender, String line) {
        List<String> tokens = Arrays.asList(line.split(" ", -1));
        return commands.dispatcher().suggest(sender, new CommandInput.Tokens(tokens.getFirst(), tokens.subList(1, tokens.size())))
                .stream().map(Suggestion::text).toList();
    }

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
        return Sender::hasPermission;
    }

    @Override
    public MessageSink<Sender> messages() {
        return (sender, message) -> sender.received.add(message.plainText());
    }

    @Override
    public CommandRegistrar<Sender> registrar() {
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
                errors.add(cause);
            }
        };
    }

    @Override
    public Capabilities capabilities() {
        return Capabilities.none();
    }
}
