package fr.traqueur.commands.jda.internal;

import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Where the slash commands of a bot live: Discord, globally or for one guild. */
public interface CommandStore {

    /**
     * Reads the slash commands Discord has.
     *
     * @return the commands, once read
     */
    CompletableFuture<List<SlashCommandData>> slashCommands();

    /**
     * Replaces the slash commands Discord has. The other commands of the bot, those of the context menus, are kept.
     *
     * @param commands the new slash commands
     * @return completed once Discord has them
     */
    CompletableFuture<Void> replaceSlashCommands(List<SlashCommandData> commands);
}
