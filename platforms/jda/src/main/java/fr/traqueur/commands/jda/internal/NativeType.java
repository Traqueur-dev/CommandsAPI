package fr.traqueur.commands.jda.internal;

import fr.traqueur.commands.argument.ArgumentShape;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.jda.GuildSender;
import fr.traqueur.commands.jda.JdaMessageKeys;
import fr.traqueur.commands.jda.JdaSender;
import fr.traqueur.commands.message.MessageKey;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.interactions.commands.OptionType;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A type whose values Discord resolves itself: a user, a member, a role, a channel or an attachment. The option of
 * a slash command gives the value; the text form, an identifier or a mention, is read for the other inputs.
 *
 * @param <T> the type of the value
 */
public final class NativeType<T> implements ArgumentType<JdaSender, T> {

    private static final Pattern SNOWFLAKE = Pattern.compile("<(?:@[!&]?|#)(\\d{1,20})>|(\\d{1,20})");

    private final Class<T> valueType;
    private final OptionType option;
    private final Set<ChannelType> channelTypes;
    private final MessageKey notFound;
    private final BiFunction<JdaSender, Long, T> lookup;

    private NativeType(Class<T> valueType, OptionType option, Set<ChannelType> channelTypes, MessageKey notFound,
                       BiFunction<JdaSender, Long, T> lookup) {
        this.valueType = valueType;
        this.option = option;
        this.channelTypes = channelTypes;
        this.notFound = notFound;
        this.lookup = lookup;
    }

    /**
     * A user, from the cache of the bot.
     *
     * @return the type
     */
    public static NativeType<User> user() {
        return new NativeType<>(User.class, OptionType.USER, Set.of(), JdaMessageKeys.USER_NOT_FOUND,
                (sender, id) -> sender.interaction().getJDA().getUserById(id));
    }

    /**
     * A member of the guild of the command.
     *
     * @return the type
     */
    public static NativeType<Member> member() {
        return new NativeType<>(Member.class, OptionType.USER, Set.of(), JdaMessageKeys.MEMBER_NOT_FOUND,
                (sender, id) -> guild(sender).map(guild -> guild.getMemberById(id)).orElse(null));
    }

    /**
     * A role of the guild of the command.
     *
     * @return the type
     */
    public static NativeType<Role> role() {
        return new NativeType<>(Role.class, OptionType.ROLE, Set.of(), JdaMessageKeys.ROLE_NOT_FOUND,
                (sender, id) -> guild(sender).map(guild -> guild.getRoleById(id)).orElse(null));
    }

    /**
     * A channel of the guild of the command, of a kind.
     *
     * @param type  the class of the channel, such as {@code TextChannel}
     * @param kinds the kinds of channel Discord offers; none for every kind
     * @param <C>   the class of the channel
     * @return the type
     */
    public static <C extends GuildChannel> NativeType<C> channel(Class<C> type, Set<ChannelType> kinds) {
        Objects.requireNonNull(type, "type");
        Set<ChannelType> copy = kinds.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(kinds));
        return new NativeType<>(type, OptionType.CHANNEL, copy, JdaMessageKeys.CHANNEL_NOT_FOUND,
                (sender, id) -> guild(sender)
                        .map(guild -> guild.getGuildChannelById(id))
                        .filter(type::isInstance)
                        .map(type::cast)
                        .orElse(null));
    }

    /**
     * A file attached to the command.
     *
     * @return the type
     */
    public static NativeType<Message.Attachment> attachment() {
        return new NativeType<>(Message.Attachment.class, OptionType.ATTACHMENT, Set.of(),
                JdaMessageKeys.ATTACHMENT_EXPECTED, (sender, id) -> null);
    }

    private static Optional<Guild> guild(JdaSender sender) {
        return sender instanceof GuildSender guild ? Optional.ofNullable(guild.guild()) : Optional.empty();
    }

    /**
     * Returns the type of the option of a slash command.
     *
     * @return the option type
     */
    public OptionType option() {
        return option;
    }

    /**
     * Returns the kinds of channel Discord offers, for a channel.
     *
     * @return the kinds, empty for every kind
     */
    public Set<ChannelType> channelTypes() {
        return channelTypes;
    }

    @Override
    public Class<T> valueType() {
        return valueType;
    }

    @Override
    public ParseResult<T> parse(JdaSender sender, String input) {
        Matcher matcher = SNOWFLAKE.matcher(input.strip());
        if (matcher.matches()) {
            String digits = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
            try {
                T value = lookup.apply(sender, Long.parseUnsignedLong(digits));
                if (value != null) {
                    return ParseResult.success(value);
                }
            } catch (NumberFormatException ignored) {
                // more than an unsigned long: no such entity
            }
        }
        return ParseResult.failure(notFound, input);
    }

    @Override
    public ArgumentShape shape() {
        return ArgumentShape.custom("discord." + option.name().toLowerCase(java.util.Locale.ROOT));
    }
}
