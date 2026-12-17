package fr.traqueur.commands.tck.memory;

import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.LabelPolicy;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.suggestion.Suggestion;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers each label of a root command in the host table, under {@code commands:<label>} too. A label in use
 * is kept by its owner, unless the command takes it over: the previous owner gets it back on unregister.
 */
final class MemoryRegistrar implements CommandRegistrar<MemorySender> {

    private final MemoryHost host;

    MemoryRegistrar(MemoryHost host) {
        this.host = host;
    }

    @Override
    public Registration register(CommandNode<MemorySender> root, Dispatcher<MemorySender> dispatcher) {
        MemoryHost.HostCommand command = new MemoryHost.HostCommand() {
            @Override
            public void execute(MemorySender sender, String label, List<String> arguments) {
                dispatcher.dispatch(sender, CommandInput.tokens(label, arguments));
            }

            @Override
            public List<String> complete(MemorySender sender, String label, List<String> arguments) {
                return dispatcher.suggest(sender, new CommandInput.Tokens(label, arguments)).stream()
                        .map(Suggestion::text).toList();
            }
        };
        Map<String, MemoryHost.HostCommand> taken = new HashMap<>();
        for (String label : root.labels()) {
            host.put("commands:" + label, command);
            if (root.labelPolicy() == LabelPolicy.TAKE_OVER) {
                host.put(label, command).ifPresent(previous -> taken.put(label, previous));
            } else {
                host.putIfAbsent(label, command);
            }
        }
        return () -> {
            for (String label : root.labels()) {
                host.remove("commands:" + label, command);
                host.remove(label, command);
                if (taken.containsKey(label)) {
                    host.putIfAbsent(label, taken.get(label));
                }
            }
        };
    }
}
