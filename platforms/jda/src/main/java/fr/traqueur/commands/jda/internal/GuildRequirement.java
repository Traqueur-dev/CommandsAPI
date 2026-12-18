package fr.traqueur.commands.jda.internal;

import fr.traqueur.commands.jda.GuildSender;
import fr.traqueur.commands.jda.JdaMessageKeys;
import fr.traqueur.commands.jda.JdaSender;
import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.requirement.Requirement;

/**
 * The command is run in one guild.
 *
 * @param guildId the identifier of the guild
 */
public record GuildRequirement(long guildId) implements Requirement<JdaSender> {

    @Override
    public boolean test(JdaSender sender) {
        return sender instanceof GuildSender guild && guild.guild() != null && guild.guild().getIdLong() == guildId;
    }

    @Override
    public String name() {
        return "guild";
    }

    @Override
    public Message failure(JdaSender sender) {
        return JdaMessageKeys.REQUIREMENT_GUILD.with("guild", Long.toUnsignedString(guildId));
    }
}
