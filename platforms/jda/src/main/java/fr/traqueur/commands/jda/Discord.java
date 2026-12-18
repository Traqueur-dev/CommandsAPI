package fr.traqueur.commands.jda;

import fr.traqueur.commands.metadata.MetadataKey;

/**
 * The metadata the Discord platform reads on the commands.
 *
 * <pre>{@code
 * Command.<JdaSender>named("secret")
 *         .metadata(Discord.EPHEMERAL, true)
 *         .executes(context -> context.sender().reply("Only you can read this."))
 * }</pre>
 */
public final class Discord {

    /**
     * Whether the replies of the command, and of its subcommands, are shown to the sender only. The nearest
     * value on the path of the command counts; without one, the replies are public. The messages of the library,
     * such as a refused permission, are always ephemeral.
     */
    public static final MetadataKey<Boolean> EPHEMERAL = MetadataKey.of("discord.ephemeral", Boolean.class);

    /** Whether the command is age-restricted: Discord shows it in age-restricted channels only. Read on a root command. */
    public static final MetadataKey<Boolean> NSFW = MetadataKey.of("discord.nsfw", Boolean.class);

    private Discord() {
    }
}
