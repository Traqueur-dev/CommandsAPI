package fr.traqueur.commands.jda;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.jda.internal.NativeType;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;

import java.util.Set;

/**
 * The argument types of the Discord platform. They become options of the matching type: Discord offers the users,
 * roles or channels to pick, and gives the value already resolved. The platform registers them for {@link User},
 * {@link Member}, {@link Role}, {@link GuildChannel}, {@link TextChannel}, {@link VoiceChannel} and
 * {@link Message.Attachment}, so a parameter of one of these classes needs no type.
 */
public final class JdaArgumentTypes {

    private JdaArgumentTypes() {
    }

    /**
     * A user; written as text, an identifier or a mention of a user the bot knows.
     *
     * @return the type, failing with {@link JdaMessageKeys#USER_NOT_FOUND}
     */
    public static ArgumentType<JdaSender, User> user() {
        return NativeType.user();
    }

    /**
     * A member of the guild of the command.
     *
     * @return the type, failing with {@link JdaMessageKeys#MEMBER_NOT_FOUND}
     */
    public static ArgumentType<JdaSender, Member> member() {
        return NativeType.member();
    }

    /**
     * A role of the guild of the command.
     *
     * @return the type, failing with {@link JdaMessageKeys#ROLE_NOT_FOUND}
     */
    public static ArgumentType<JdaSender, Role> role() {
        return NativeType.role();
    }

    /**
     * A channel of the guild of the command. Discord offers the channels of the given kinds only.
     *
     * <pre>{@code
     * .argument("thread", JdaArgumentTypes.channel(ThreadChannel.class, ChannelType.GUILD_PUBLIC_THREAD))
     * }</pre>
     *
     * @param type  the class of the channel
     * @param kinds the kinds of channel to offer; none for every kind
     * @param <C>   the class of the channel
     * @return the type, failing with {@link JdaMessageKeys#CHANNEL_NOT_FOUND}
     */
    public static <C extends GuildChannel> ArgumentType<JdaSender, C> channel(Class<C> type, ChannelType... kinds) {
        return NativeType.channel(type, Set.of(kinds));
    }

    /**
     * A file attached to the command. Only a slash command gives one.
     *
     * @return the type, failing with {@link JdaMessageKeys#ATTACHMENT_EXPECTED} on a text
     */
    public static ArgumentType<JdaSender, Message.Attachment> attachment() {
        return NativeType.attachment();
    }
}
