package fr.traqueur.commands.jda.internal;

import fr.traqueur.commands.jda.GuildSender;
import fr.traqueur.commands.jda.JdaMessageKeys;
import fr.traqueur.commands.jda.JdaSender;
import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.requirement.Requirement;

/**
 * The sender is a member with a role.
 *
 * @param roleId the identifier of the role
 */
public record RoleRequirement(long roleId) implements Requirement<JdaSender> {

    @Override
    public boolean test(JdaSender sender) {
        return sender instanceof GuildSender guild
                && guild.member().getRoles().stream().anyMatch(role -> role.getIdLong() == roleId);
    }

    @Override
    public String name() {
        return "role";
    }

    @Override
    public Message failure(JdaSender sender) {
        return JdaMessageKeys.REQUIREMENT_ROLE.with("role", Long.toUnsignedString(roleId));
    }
}
