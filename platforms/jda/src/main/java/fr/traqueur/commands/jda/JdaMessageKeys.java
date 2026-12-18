package fr.traqueur.commands.jda;

import fr.traqueur.commands.message.MessageKey;

import java.util.Map;

/**
 * The keys of the messages of the Discord platform. The platform gives an English text for each; a bot replaces
 * them with its own {@link fr.traqueur.commands.message.MessageSource}.
 */
public final class JdaMessageKeys {

    /** No user has the identifier or the mention given; value: {@code input}. */
    public static final MessageKey USER_NOT_FOUND = MessageKey.of("jda.argument.user.not-found");

    /** No member of the guild has the identifier or the mention given; value: {@code input}. */
    public static final MessageKey MEMBER_NOT_FOUND = MessageKey.of("jda.argument.member.not-found");

    /** No role of the guild has the identifier or the mention given; value: {@code input}. */
    public static final MessageKey ROLE_NOT_FOUND = MessageKey.of("jda.argument.role.not-found");

    /** No channel of the expected kind has the identifier or the mention given; value: {@code input}. */
    public static final MessageKey CHANNEL_NOT_FOUND = MessageKey.of("jda.argument.channel.not-found");

    /** An attachment was expected, which only the option of a slash command can give; value: {@code input}. */
    public static final MessageKey ATTACHMENT_EXPECTED = MessageKey.of("jda.argument.attachment.expected");

    /** The command is for a guild the sender is not in; value: {@code guild}, the identifier of the guild. */
    public static final MessageKey REQUIREMENT_GUILD = MessageKey.of("jda.requirement.guild");

    /** The sender lacks a role; value: {@code role}, the identifier of the role. */
    public static final MessageKey REQUIREMENT_ROLE = MessageKey.of("jda.requirement.role");

    static final Map<String, String> TEXTS = Map.of(
            USER_NOT_FOUND.id(), "No user matches '{input}'.",
            MEMBER_NOT_FOUND.id(), "No member of this server matches '{input}'.",
            ROLE_NOT_FOUND.id(), "No role of this server matches '{input}'.",
            CHANNEL_NOT_FOUND.id(), "No channel matches '{input}'.",
            ATTACHMENT_EXPECTED.id(), "Attach a file to the command.",
            REQUIREMENT_GUILD.id(), "This command cannot be used on this server.",
            REQUIREMENT_ROLE.id(), "You do not have the role this command requires.");

    private JdaMessageKeys() {
    }
}
