package fr.traqueur.commands.tck.memory;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A host with a table of commands by label, as a command map: what owns a label runs it.
 */
public final class MemoryHost {

    /** What a label runs. */
    public interface HostCommand {
        void execute(MemorySender sender, String label, List<String> arguments);

        List<String> complete(MemorySender sender, String label, List<String> arguments);
    }

    /** The command of another plugin. */
    public static final HostCommand FOREIGN = new HostCommand() {
        @Override
        public void execute(MemorySender sender, String label, List<String> arguments) {
            sender.receive("foreign");
        }

        @Override
        public List<String> complete(MemorySender sender, String label, List<String> arguments) {
            return List.of();
        }
    };

    private final Map<String, HostCommand> commands = new ConcurrentHashMap<>();

    public Optional<HostCommand> get(String label) {
        return Optional.ofNullable(commands.get(key(label)));
    }

    public Optional<HostCommand> put(String label, HostCommand command) {
        return Optional.ofNullable(commands.put(key(label), command));
    }

    public void putIfAbsent(String label, HostCommand command) {
        commands.putIfAbsent(key(label), command);
    }

    public void remove(String label, HostCommand command) {
        commands.remove(key(label), command);
    }

    public void execute(MemorySender sender, String line) {
        List<String> words = List.of(line.split(" ", -1));
        get(words.getFirst()).ifPresentOrElse(
                command -> command.execute(sender, words.getFirst(), words.subList(1, words.size())),
                () -> sender.receive("unknown"));
    }

    public List<String> complete(MemorySender sender, String line) {
        List<String> words = List.of(line.split(" ", -1));
        return get(words.getFirst())
                .map(command -> command.complete(sender, words.getFirst(), words.subList(1, words.size())))
                .orElse(List.of());
    }

    private static String key(String label) {
        return label.toLowerCase(Locale.ROOT);
    }
}
