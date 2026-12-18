package fr.traqueur.commands.jda;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.CommandManagerBuilder;
import net.dv8tion.jda.api.JDA;

/**
 * Creates the command manager of a Discord bot.
 *
 * <pre>{@code
 * JDA jda = JDABuilder.createLight(token).build().awaitReady();
 * CommandManager<JdaSender> commands = JdaCommands.create(jda);
 * commands.register(Command.<JdaSender>named("ping")
 *         .description("Measures the latency of the bot")
 *         .executes(context -> context.sender().reply("Pong: " + jda.getGatewayPing() + " ms"))
 *         .build());
 * }</pre>
 */
public final class JdaCommands {

    private JdaCommands() {
    }

    /**
     * Starts the command manager of the global commands of a bot, to install addons or to give the bot's texts.
     *
     * @param jda the bot
     * @return the builder of the manager
     */
    public static CommandManagerBuilder<JdaSender> builder(JDA jda) {
        return builder(JdaPlatform.builder(jda).build());
    }

    /**
     * Starts the command manager of the commands of a bot in one guild.
     *
     * @param jda     the bot, ready
     * @param guildId the identifier of the guild
     * @return the builder of the manager
     */
    public static CommandManagerBuilder<JdaSender> builder(JDA jda, long guildId) {
        return builder(JdaPlatform.builder(jda).guild(guildId).build());
    }

    /**
     * Starts the command manager of a platform configured with {@link JdaPlatform#builder(JDA)}, for instance
     * with its own permissions.
     *
     * @param platform the platform
     * @return the builder of the manager
     */
    public static CommandManagerBuilder<JdaSender> builder(JdaPlatform platform) {
        return CommandManager.builder(platform);
    }

    /**
     * Creates the command manager of the global commands of a bot, with the default texts.
     *
     * @param jda the bot
     * @return the manager
     */
    public static CommandManager<JdaSender> create(JDA jda) {
        return builder(jda).build();
    }

    /**
     * Creates the command manager of the commands of a bot in one guild, with the default texts.
     *
     * @param jda     the bot, ready
     * @param guildId the identifier of the guild
     * @return the manager
     */
    public static CommandManager<JdaSender> create(JDA jda, long guildId) {
        return builder(jda, guildId).build();
    }
}
