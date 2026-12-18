package fr.traqueur.commands.jda;

import fr.traqueur.commands.jda.internal.CommandStore;
import gnu.trove.map.TLongObjectMap;
import gnu.trove.map.hash.TLongObjectHashMap;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.ISnowflake;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.unions.GuildChannelUnion;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.interactions.AutoCompleteQuery;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.InteractionHook;
import net.dv8tion.jda.api.interactions.InteractionType;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.CommandAutoCompleteInteraction;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.SlashCommandInteraction;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.requests.restaction.WebhookMessageCreateAction;
import net.dv8tion.jda.api.requests.restaction.interactions.AutoCompleteCallbackAction;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import net.dv8tion.jda.api.utils.data.DataObject;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Discord, as the tests see it: the slash commands of the bot, the users and the guild, and the interactions they
 * send. The interactions carry real {@link OptionMapping}s, built from the JSON Discord sends; their answers are
 * recorded.
 */
final class FakeDiscord implements CommandStore {

    /** An answer to an interaction. */
    record Reply(long user, String text, boolean ephemeral, boolean followUp) {
    }

    final JDA jda = mock(JDA.class);
    final Guild guild = mock(Guild.class);
    final TextChannel channel = mock(TextChannel.class, org.mockito.Mockito.withSettings()
            .extraInterfaces(MessageChannelUnion.class, GuildChannelUnion.class));
    final Map<String, SlashCommandData> commands = new LinkedHashMap<>();
    final List<Reply> replies = new CopyOnWriteArrayList<>();
    final List<Long> deferrals = new CopyOnWriteArrayList<>();
    int reads;
    int writes;

    private final AtomicLong ids = new AtomicLong(1000);

    FakeDiscord() {
        when(guild.getIdLong()).thenReturn(1L);
    }

    /** A platform on this Discord, which sends each change at once and runs the asynchronous commands in place. */
    JdaPlatform.Builder platform() {
        return JdaPlatform.builder(jda).store(this).syncDelay(Duration.ZERO).executor(Runnable::run);
    }

    @Override
    public CompletableFuture<List<SlashCommandData>> slashCommands() {
        reads++;
        return CompletableFuture.completedFuture(List.copyOf(commands.values()));
    }

    @Override
    public CompletableFuture<Void> replaceSlashCommands(List<SlashCommandData> replacement) {
        writes++;
        commands.clear();
        // as Discord stores them: a copy, not the objects of the platform
        replacement.forEach(command -> commands.put(command.getName(), SlashCommandData.fromData(command.toData())));
        return CompletableFuture.completedFuture(null);
    }

    User user(String name) {
        long id = ids.incrementAndGet();
        User user = mock(User.class);
        when(user.getIdLong()).thenReturn(id);
        when(user.getName()).thenReturn(name);
        when(jda.getUserById(id)).thenReturn(user);
        return user;
    }

    Member member(User user) {
        long id = user.getIdLong();
        Member member = mock(Member.class);
        when(member.getUser()).thenReturn(user);
        when(member.getIdLong()).thenReturn(id);
        when(member.getGuild()).thenReturn(guild);
        when(guild.getMemberById(id)).thenReturn(member);
        return member;
    }

    /** The texts a user received, in order. */
    List<String> texts(User user) {
        return replies.stream().filter(reply -> reply.user() == user.getIdLong()).map(Reply::text).toList();
    }

    /** An option as Discord sends it: its text, and the entities it resolved. */
    OptionMapping option(String name, OptionType type, String value, ISnowflake... resolved) {
        TLongObjectMap<Object> entities = new TLongObjectHashMap<>();
        for (ISnowflake entity : resolved) {
            entities.put(entity.getIdLong(), entity);
        }
        DataObject data = DataObject.empty().put("name", name).put("type", type.getKey()).put("value", value);
        // without a JDA: OptionMapping casts it to its implementation, for the mentions of the option only
        return new OptionMapping(data, entities, null, guild);
    }

    /** An attachment option. */
    OptionMapping attachment(String name, Message.Attachment attachment) {
        TLongObjectMap<Object> entities = new TLongObjectHashMap<>();
        entities.put(attachment.getIdLong(), attachment);
        DataObject data = DataObject.empty().put("name", name).put("type", OptionType.ATTACHMENT.getKey())
                .put("value", Long.toString(attachment.getIdLong()));
        // without a JDA: OptionMapping casts it to its implementation, for the mentions of the option only
        return new OptionMapping(data, entities, null, guild);
    }

    /**
     * A slash command run by a user, a member of the guild if {@code member} is given.
     *
     * @param path the name of the command, then of its group and subcommand
     */
    SlashCommandInteraction slash(User user, Member member, List<String> path, List<OptionMapping> options) {
        SlashCommandInteraction interaction = mock(SlashCommandInteraction.class);
        when(interaction.getType()).thenReturn(InteractionType.COMMAND);
        caller(user, member, interaction);
        when(interaction.getName()).thenReturn(path.getFirst());
        when(interaction.getSubcommandGroup()).thenReturn(path.size() == 3 ? path.get(1) : null);
        when(interaction.getSubcommandName()).thenReturn(path.size() >= 2 ? path.getLast() : null);
        when(interaction.getOptions()).thenReturn(options);
        answers(user.getIdLong(), interaction);
        return interaction;
    }

    /** The completion of an option: the {@code focused} one, whose text is being typed. */
    CommandAutoCompleteInteraction completion(User user, Member member, List<String> path, List<OptionMapping> options,
                                              OptionMapping focused, List<String> choices) {
        CommandAutoCompleteInteraction interaction = mock(CommandAutoCompleteInteraction.class);
        when(interaction.getType()).thenReturn(InteractionType.COMMAND_AUTOCOMPLETE);
        caller(user, member, interaction);
        when(interaction.getName()).thenReturn(path.getFirst());
        when(interaction.getSubcommandGroup()).thenReturn(path.size() == 3 ? path.get(1) : null);
        when(interaction.getSubcommandName()).thenReturn(path.size() >= 2 ? path.getLast() : null);
        List<OptionMapping> all = new ArrayList<>(options);
        all.add(focused);
        when(interaction.getOptions()).thenReturn(all);
        when(interaction.getFocusedOption()).thenReturn(new AutoCompleteQuery(focused));
        AutoCompleteCallbackAction action = mock(AutoCompleteCallbackAction.class);
        when(interaction.replyChoices(anyCollection())).thenAnswer(invocation -> {
            Collection<Command.Choice> given = invocation.getArgument(0);
            given.forEach(choice -> choices.add(choice.getName()));
            return action;
        });
        return interaction;
    }

    private void caller(User user, Member member, net.dv8tion.jda.api.interactions.Interaction interaction) {
        when(interaction.getUser()).thenReturn(user);
        when(interaction.getMember()).thenReturn(member);
        when(interaction.getGuild()).thenReturn(member == null ? null : guild);
        when(interaction.getChannel()).thenReturn(channel);
        when(interaction.getUserLocale()).thenReturn(DiscordLocale.FRENCH);
        when(interaction.getJDA()).thenReturn(jda);
    }

    /** Records the answers: a reply, a deferral, then follow-ups through the hook. */
    private void answers(long user, SlashCommandInteraction interaction) {
        AtomicBoolean acknowledged = new AtomicBoolean();
        when(interaction.isAcknowledged()).thenAnswer(invocation -> acknowledged.get());
        when(interaction.reply(any(MessageCreateData.class))).thenAnswer(invocation -> {
            if (!acknowledged.compareAndSet(false, true)) {
                throw new IllegalStateException("This interaction has already been acknowledged or replied to");
            }
            MessageCreateData message = invocation.getArgument(0);
            return replyAction(user, message.getContent());
        });
        when(interaction.deferReply(anyBoolean())).thenAnswer(invocation -> {
            if (!acknowledged.compareAndSet(false, true)) {
                throw new IllegalStateException("This interaction has already been acknowledged or replied to");
            }
            deferrals.add(user);
            return mock(ReplyCallbackAction.class);
        });
        InteractionHook hook = mock(InteractionHook.class);
        when(interaction.getHook()).thenReturn(hook);
        when(hook.sendMessage(any(MessageCreateData.class))).thenAnswer(invocation -> {
            MessageCreateData message = invocation.getArgument(0);
            return followUp(user, message.getContent());
        });
    }

    private ReplyCallbackAction replyAction(long user, String text) {
        ReplyCallbackAction action = mock(ReplyCallbackAction.class);
        AtomicBoolean ephemeral = new AtomicBoolean();
        when(action.setEphemeral(anyBoolean())).thenAnswer(invocation -> {
            ephemeral.set(invocation.getArgument(0));
            return action;
        });
        doAnswer(invocation -> replies.add(new Reply(user, text, ephemeral.get(), false))).when(action).queue();
        return action;
    }

    @SuppressWarnings("unchecked")
    private WebhookMessageCreateAction<Message> followUp(long user, String text) {
        WebhookMessageCreateAction<Message> action = mock(WebhookMessageCreateAction.class);
        AtomicBoolean ephemeral = new AtomicBoolean();
        when(action.setEphemeral(anyBoolean())).thenAnswer(invocation -> {
            ephemeral.set(invocation.getArgument(0));
            return action;
        });
        doAnswer(invocation -> replies.add(new Reply(user, text, ephemeral.get(), true))).when(action).queue();
        return action;
    }
}
