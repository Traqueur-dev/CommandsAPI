package fr.traqueur.commands.jda.internal;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.requests.restaction.CommandListUpdateAction;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The commands of a bot on Discord, through the REST API of JDA.
 */
public final class JdaCommandStore implements CommandStore {

    private final JDA jda;
    private final Long guildId;

    /**
     * Creates the store.
     *
     * @param jda     the bot
     * @param guildId the guild of the commands, or {@code null} for the global commands
     */
    public JdaCommandStore(JDA jda, Long guildId) {
        this.jda = jda;
        this.guildId = guildId;
    }

    @Override
    public CompletableFuture<List<SlashCommandData>> slashCommands() {
        return retrieve().thenApply(commands -> commands.stream()
                .filter(command -> command.getType() == Command.Type.SLASH)
                .map(SlashCommandData::fromCommand)
                .toList());
    }

    @Override
    public CompletableFuture<Void> replaceSlashCommands(List<SlashCommandData> commands) {
        return retrieve().thenCompose(current -> {
            CommandListUpdateAction update = guildId == null ? jda.updateCommands() : guild().updateCommands();
            return update.addCommands(commands)
                    .addCommands(current.stream()
                            .filter(command -> command.getType() != Command.Type.SLASH)
                            .map(CommandData::fromCommand)
                            .toList())
                    .submit();
        }).thenApply(updated -> null);
    }

    private CompletableFuture<List<Command>> retrieve() {
        try {
            RestAction<List<Command>> action = guildId == null ? jda.retrieveCommands() : guild().retrieveCommands();
            return action.submit();
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    private Guild guild() {
        Guild guild = jda.getGuildById(guildId);
        if (guild == null) {
            throw new IllegalStateException("The bot is not in the guild " + Long.toUnsignedString(guildId)
                    + ", or JDA has not loaded it yet: create the manager after jda.awaitReady()");
        }
        return guild;
    }
}
