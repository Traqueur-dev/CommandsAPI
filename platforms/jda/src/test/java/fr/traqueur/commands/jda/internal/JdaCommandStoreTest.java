package fr.traqueur.commands.jda.internal;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.interactions.IntegrationType;
import net.dv8tion.jda.api.interactions.InteractionContextType;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.localization.LocalizationMap;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.requests.restaction.CommandListUpdateAction;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JdaCommandStoreTest {

    private final JDA jda = mock(JDA.class);

    @SuppressWarnings("unchecked")
    private void remote(Command... commands) {
        RestAction<List<Command>> retrieve = mock(RestAction.class);
        when(retrieve.submit()).thenReturn(CompletableFuture.completedFuture(List.of(commands)));
        when(jda.retrieveCommands()).thenReturn(retrieve);
    }

    private static Command command(Command.Type type, String name) {
        LocalizationMap localizations = mock(LocalizationMap.class);
        when(localizations.toMap()).thenReturn(Map.of());
        Command command = mock(Command.class);
        when(command.getType()).thenReturn(type);
        when(command.getName()).thenReturn(name);
        when(command.getDefaultPermissions()).thenReturn(DefaultMemberPermissions.ENABLED);
        when(command.getContexts()).thenReturn(EnumSet.of(InteractionContextType.GUILD));
        when(command.getIntegrationTypes()).thenReturn(EnumSet.of(IntegrationType.GUILD_INSTALL));
        when(command.getNameLocalizations()).thenReturn(localizations);
        when(command.getDescriptionLocalizations()).thenReturn(localizations);
        return command;
    }

    @Test
    void theSlashCommandsAreReplacedAndTheContextMenusKept() {
        remote(command(Command.Type.SLASH, "old"), command(Command.Type.USER, "Report"),
                command(Command.Type.MESSAGE, "Translate"));
        List<CommandData> sent = new ArrayList<>();
        CommandListUpdateAction update = mock(CommandListUpdateAction.class);
        when(update.addCommands(anyCollection())).thenAnswer(invocation -> {
            Collection<? extends CommandData> commands = invocation.getArgument(0);
            sent.addAll(commands);
            return update;
        });
        when(update.submit()).thenReturn(CompletableFuture.completedFuture(List.of()));
        when(jda.updateCommands()).thenReturn(update);

        new JdaCommandStore(jda, null).replaceSlashCommands(List.of(Commands.slash("new", "New"))).join();

        assertEquals(List.of("new", "Report", "Translate"), sent.stream().map(CommandData::getName).toList());
        assertEquals(List.of(Command.Type.SLASH, Command.Type.USER, Command.Type.MESSAGE),
                sent.stream().map(CommandData::getType).toList());
    }

    @Test
    void aGuildNotLoadedIsReported() {
        CompletionException failure = assertThrows(CompletionException.class,
                () -> new JdaCommandStore(jda, 42L).slashCommands().join());

        IllegalStateException cause = assertInstanceOf(IllegalStateException.class, failure.getCause());
        assertTrue(cause.getMessage().contains("awaitReady"), cause.getMessage());
    }
}
