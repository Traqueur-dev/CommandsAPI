package fr.traqueur.commands.jda;

import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.jda.internal.GuildRequirement;
import fr.traqueur.commands.jda.internal.RoleRequirement;

/**
 * The requirements of the Discord platform. A command for guilds only needs none: it declares
 * {@code senderType(GuildSender.class)}.
 */
public final class JdaRequirements {

    private JdaRequirements() {
    }

    /**
     * The command is run in one guild.
     *
     * @param guildId the identifier of the guild
     * @return the requirement, failing with {@link JdaMessageKeys#REQUIREMENT_GUILD}
     */
    public static Requirement<JdaSender> inGuild(long guildId) {
        return new GuildRequirement(guildId);
    }

    /**
     * The sender is a member with a role, in the guild of the command.
     *
     * @param roleId the identifier of the role
     * @return the requirement, failing with {@link JdaMessageKeys#REQUIREMENT_ROLE}
     */
    public static Requirement<JdaSender> hasRole(long roleId) {
        return new RoleRequirement(roleId);
    }
}
