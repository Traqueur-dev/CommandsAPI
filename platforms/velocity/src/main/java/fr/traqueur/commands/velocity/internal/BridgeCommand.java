package fr.traqueur.commands.velocity.internal;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.RawCommand;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.Dispatcher;
import fr.traqueur.commands.suggestion.Suggestion;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The Velocity command standing for a root command of the library: it hands the raw line to the dispatcher.
 *
 * <p>It does not answer {@code hasPermission}: Velocity would take a command the sender cannot use for an unknown
 * one, and forward it to the backend server, which may have a command of the same name. The library answers
 * instead, with its permission message.</p>
 */
final class BridgeCommand implements RawCommand {

    private final Dispatcher<CommandSource> dispatcher;

    BridgeCommand(Dispatcher<CommandSource> dispatcher) {
        this.dispatcher = dispatcher;
    }

    @Override
    public void execute(Invocation invocation) {
        String arguments = invocation.arguments();
        List<String> tokens = arguments.isBlank() ? List.of() : Arrays.asList(arguments.split(" "));
        dispatcher.dispatch(invocation.source(), CommandInput.tokens(label(invocation), tokens));
    }

    /** The arguments keep a trailing empty one: after a space, the next argument is completed. */
    @Override
    public List<String> suggest(Invocation invocation) {
        List<String> tokens = Arrays.asList(invocation.arguments().split(" ", -1));
        return dispatcher.suggest(invocation.source(), new CommandInput.Tokens(label(invocation), tokens)).stream()
                .map(Suggestion::text)
                .toList();
    }

    private static String label(Invocation invocation) {
        return invocation.alias().toLowerCase(Locale.ROOT);
    }
}
