package fr.traqueur.commands.jda;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.CommandBuilder;
import fr.traqueur.commands.command.InvalidCommandException;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.message.MessageKey;
import fr.traqueur.commands.suggestion.Suggestion;
import fr.traqueur.commands.suggestion.SuggestionProvider;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.interactions.InteractionContextType;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JdaPlatformTest {

    private FakeDiscord discord;
    private User alice;
    private Member member;

    @BeforeEach
    void setUp() {
        discord = new FakeDiscord();
        alice = discord.user("alice");
        member = discord.member(alice);
    }

    private CommandManager<JdaSender> manager(JdaPermissions permissions) {
        return JdaCommands.builder(discord.platform().permissions(permissions).build()).build();
    }

    private CommandManager<JdaSender> manager() {
        return manager(JdaPermissions.discord());
    }

    private static CommandBuilder<JdaSender> command(String name) {
        return Command.<JdaSender>named(name).executes(context -> {
        });
    }

    private void run(CommandManager<JdaSender> commands, User user, Member as, List<String> path, OptionMapping... options) {
        listener(commands).run(discord.slash(user, as, path, List.of(options)));
    }

    private static fr.traqueur.commands.jda.internal.InteractionListener listener(CommandManager<JdaSender> commands) {
        return ((JdaPlatform) commands.platform()).listener();
    }

    private static Object value(ParseResult<?> result) {
        return assertInstanceOf(ParseResult.Success.class, result).value();
    }

    private static MessageKey reason(ParseResult<?> result) {
        return assertInstanceOf(ParseResult.Failure.class, result).reason().key();
    }

    @Test
    void aRootCommandBecomesASlashCommandPerLabel() {
        manager().register(command("give")
                .aliases("g")
                .description("Gives an item")
                .permission("ban_members")
                .senderType(GuildSender.class)
                .metadata(Discord.NSFW, true)
                .argument(Parameter.required("target", User.class).withDescription("Who receives it"))
                .argument(Parameter.optional("amount", ArgumentTypes.integer(1, 64), 1))
                .build());

        assertEquals(Set.of("give", "g"), discord.commands.keySet());
        SlashCommandData give = discord.commands.get("give");
        assertEquals("Gives an item", give.getDescription());
        assertEquals(Permission.BAN_MEMBERS.getRawValue(), give.getDefaultPermissions().getPermissionsRaw());
        assertEquals(Set.of(InteractionContextType.GUILD), give.getContexts());
        assertTrue(give.isNSFW());

        OptionData target = give.getOptions().get(0);
        assertEquals(OptionType.USER, target.getType());
        assertEquals("Who receives it", target.getDescription());
        assertTrue(target.isRequired());
        OptionData amount = give.getOptions().get(1);
        assertEquals(OptionType.INTEGER, amount.getType());
        assertEquals(1L, amount.getMinValue().longValue());
        assertEquals(64L, amount.getMaxValue().longValue());
        assertFalse(amount.isRequired());
        assertEquals(give.toData().getArray("options").toString(),
                discord.commands.get("g").toData().getArray("options").toString());
    }

    enum Color { RED, GREEN }

    @Test
    void subcommandsBecomeSubcommandsAndGroups() {
        manager().register(Command.<JdaSender>named("roles")
                .subcommand(Command.<JdaSender>named("admin")
                        .subcommand(command("grant")
                                .argument("role", Role.class)
                                .argument("where", TextChannel.class)
                                .argument("file", Message.Attachment.class)))
                .subcommand(command("paint")
                        .argument("color", Color.class)
                        .argument("name", String.class)
                        .suggests("name", SuggestionProvider.of("a", "b")))
                .build());

        SlashCommandData roles = discord.commands.get("roles");
        assertEquals("/roles", roles.getDescription());
        SubcommandData grant = roles.getSubcommandGroups().getFirst().getSubcommands().getFirst();
        assertEquals("admin", roles.getSubcommandGroups().getFirst().getName());
        assertEquals(List.of(OptionType.ROLE, OptionType.CHANNEL, OptionType.ATTACHMENT),
                grant.getOptions().stream().map(OptionData::getType).toList());
        assertEquals(Set.of(ChannelType.TEXT), grant.getOptions().get(1).getChannelTypes());

        SubcommandData paint = roles.getSubcommands().getFirst();
        OptionData color = paint.getOptions().get(0);
        assertEquals(List.of("red", "green"), color.getChoices().stream().map(c -> c.getAsString()).toList());
        assertFalse(color.isAutoComplete());
        assertTrue(paint.getOptions().get(1).isAutoComplete());
    }

    @Test
    void whatDiscordWouldRefuseIsRefusedAtRegistration() {
        CommandManager<JdaSender> commands = manager();

        InvalidCommandException permission = assertThrows(InvalidCommandException.class,
                () -> commands.register(command("ban").permission("shop.ban").build()));
        assertTrue(permission.getMessage().contains("not a Discord permission"), permission.getMessage());
        assertThrows(InvalidCommandException.class, () -> commands.register(Command.<JdaSender>named("a")
                .subcommand(Command.<JdaSender>named("b").subcommand(Command.<JdaSender>named("c")
                        .subcommand(command("d"))))
                .build()));
        assertThrows(InvalidCommandException.class,
                () -> commands.register(command("long").description("x".repeat(101)).build()));
        CommandBuilder<JdaSender> many = command("many");
        IntStream.range(0, 26).forEach(i -> many.argument(Parameter.optional("p" + i, String.class)));
        assertThrows(InvalidCommandException.class, () -> commands.register(many.build()));

        assertTrue(commands.commands().isEmpty());
        assertTrue(discord.commands.isEmpty());
    }

    @Test
    void aBotHasAHundredSlashCommandsAtMost() {
        CommandManager<JdaSender> commands = manager();
        IntStream.range(0, 50).forEach(i -> commands.register(command("c" + i).aliases("a" + i).build()));

        InvalidCommandException refused = assertThrows(InvalidCommandException.class,
                () -> commands.register(command("last").build()));

        assertTrue(refused.getMessage().contains("101"), refused.getMessage());
        assertEquals(100, discord.commands.size());
    }

    @Test
    void ownPermissionsTakeAnyNameAndAreNotSentToDiscord() {
        CommandManager<JdaSender> commands = manager((sender, permission) -> permission.equals("shop.ban"));
        commands.register(command("ban").permission("shop.ban").build());

        assertEquals(net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions.ENABLED,
                discord.commands.get("ban").getDefaultPermissions());
    }

    @Test
    void theNamesAreLowerCasedAndTheOptionsFoundAgain() {
        List<Object> seen = new ArrayList<>();
        CommandManager<JdaSender> commands = manager();
        commands.register(Command.<JdaSender>named("Ping")
                .argument("maxCount", int.class)
                .executes(context -> seen.add(context.get("maxCount")))
                .build());

        assertEquals(Set.of("ping"), discord.commands.keySet());
        assertEquals("maxcount", discord.commands.get("ping").getOptions().getFirst().getName());
        run(commands, alice, member, List.of("ping"), discord.option("maxcount", OptionType.INTEGER, "7"));

        assertEquals(List.of(7), seen);
    }

    @Test
    void theEntitiesDiscordResolvedAreGivenAsTheyAre() {
        Role role = mock(Role.class);
        when(role.getIdLong()).thenReturn(77L);
        TextChannel text = discord.channel;
        when(text.getIdLong()).thenReturn(88L);
        Message.Attachment file = mock(Message.Attachment.class);
        when(file.getIdLong()).thenReturn(99L);
        Map<String, Object> seen = new HashMap<>();
        CommandManager<JdaSender> commands = manager();
        commands.register(Command.<JdaSender>named("inspect")
                .argument("user", User.class)
                .argument("member", Member.class)
                .argument("role", Role.class)
                .argument("channel", TextChannel.class)
                .argument("file", Message.Attachment.class)
                .executes(context -> List.of("user", "member", "role", "channel", "file")
                        .forEach(name -> seen.put(name, context.get(name))))
                .build());
        String id = Long.toString(alice.getIdLong());

        run(commands, alice, member, List.of("inspect"),
                discord.option("user", OptionType.USER, id, member),
                discord.option("member", OptionType.USER, id, member),
                discord.option("role", OptionType.ROLE, "77", role),
                discord.option("channel", OptionType.CHANNEL, "88", text),
                discord.attachment("file", file));

        assertSame(alice, seen.get("user"));
        assertSame(member, seen.get("member"));
        assertSame(role, seen.get("role"));
        assertSame(text, seen.get("channel"));
        assertSame(file, seen.get("file"));
        assertEquals(List.of(), discord.texts(alice));
    }

    @Test
    void theNativeTypesReadIdentifiersAndMentions() {
        Role role = mock(Role.class);
        when(discord.guild.getRoleById(77L)).thenReturn(role);
        JdaSender sender = JdaSender.of(discord.slash(alice, member, List.of("x"), List.of()), false);
        String id = Long.toString(alice.getIdLong());

        assertSame(alice, value(JdaArgumentTypes.user().parse(sender, "<@" + id + ">")));
        assertSame(member, value(JdaArgumentTypes.member().parse(sender, "<@!" + id + ">")));
        assertSame(member, value(JdaArgumentTypes.member().parse(sender, id)));
        assertSame(role, value(JdaArgumentTypes.role().parse(sender, "<@&77>")));
        assertEquals(JdaMessageKeys.ROLE_NOT_FOUND, reason(JdaArgumentTypes.role().parse(sender, "<@&78>")));
        assertEquals(JdaMessageKeys.USER_NOT_FOUND, reason(JdaArgumentTypes.user().parse(sender, "alice")));
        assertEquals(JdaMessageKeys.ATTACHMENT_EXPECTED, reason(JdaArgumentTypes.attachment().parse(sender, "1")));
        JdaSender direct = JdaSender.of(discord.slash(alice, null, List.of("x"), List.of()), false);
        assertEquals(JdaMessageKeys.MEMBER_NOT_FOUND, reason(JdaArgumentTypes.member().parse(direct, id)));
    }

    @Test
    void theRepliesArePublicUnlessTheCommandIsEphemeral() {
        CommandManager<JdaSender> commands = manager();
        commands.register(Command.<JdaSender>named("say").executes(context -> {
            context.sender().reply("first");
            context.sender().reply("second");
        }).build());
        commands.register(Command.<JdaSender>named("secret")
                .metadata(Discord.EPHEMERAL, true)
                .subcommand(Command.<JdaSender>named("show").executes(context -> context.sender().reply("hidden")))
                .build());

        run(commands, alice, member, List.of("say"));
        run(commands, alice, member, List.of("secret", "show"));

        assertEquals(List.of(
                new FakeDiscord.Reply(alice.getIdLong(), "first", false, false),
                new FakeDiscord.Reply(alice.getIdLong(), "second", false, true),
                new FakeDiscord.Reply(alice.getIdLong(), "hidden", true, false)), discord.replies);
    }

    @Test
    void theMessagesOfTheLibraryAreEphemeral() {
        CommandManager<JdaSender> commands = manager();
        commands.register(command("ban").permission("BAN_MEMBERS").build());

        run(commands, alice, member, List.of("ban"));

        assertEquals(List.of(new FakeDiscord.Reply(alice.getIdLong(), "You do not have the permission to use this command.",
                true, false)), discord.replies);
    }

    @Test
    void anAsynchronousCommandIsDeferredOnceItsChecksPass() {
        CommandManager<JdaSender> commands = manager();
        commands.register(Command.<JdaSender>named("backup").async()
                .metadata(Discord.EPHEMERAL, true)
                .executes(context -> context.sender().reply("done"))
                .build());
        commands.register(command("purge").async().permission("ADMINISTRATOR").build());

        run(commands, alice, member, List.of("backup"));
        run(commands, alice, member, List.of("purge"));

        assertEquals(List.of(alice.getIdLong()), discord.deferrals);
        assertEquals(new FakeDiscord.Reply(alice.getIdLong(), "done", true, true), discord.replies.get(0));
        // refused before it went asynchronous: answered directly
        assertEquals(new FakeDiscord.Reply(alice.getIdLong(), "You do not have the permission to use this command.",
                true, false), discord.replies.get(1));
    }

    @Test
    void theDiscordPermissionsAreThoseOfTheMemberInTheChannel() {
        when(member.hasPermission(discord.channel, Permission.BAN_MEMBERS)).thenReturn(true);
        List<String> runs = new ArrayList<>();
        CommandManager<JdaSender> commands = manager();
        commands.register(Command.<JdaSender>named("ban").permission("BAN_MEMBERS")
                .executes(context -> runs.add(context.sender().getClass().getSimpleName())).build());

        run(commands, alice, member, List.of("ban"));
        run(commands, alice, null, List.of("ban"));

        assertEquals(List.of("GuildSender"), runs);
        assertEquals(List.of("You do not have the permission to use this command."), discord.texts(alice));
    }

    @Test
    void theLocaleIsTheOneOfTheClient() {
        JdaPlatform platform = discord.platform().build();
        JdaSender sender = JdaSender.of(discord.slash(alice, member, List.of("x"), List.of()), false);

        assertEquals(Locale.FRENCH, platform.senders().locale(sender));
        assertEquals("server member", platform.senders().typeName(GuildSender.class));
    }

    @Test
    void theCompletionsBecomeChoicesOfTheTypeOfTheOption() {
        CommandManager<JdaSender> commands = manager();
        commands.register(command("count")
                .argument("number", int.class)
                .suggests("number", (sender, input) -> List.of(Suggestion.of("1"), Suggestion.of("x"), Suggestion.of("3")))
                .argument("word", String.class)
                .suggests("word", (sender, input) -> IntStream.range(0, 40).mapToObj(i -> Suggestion.of(input + i)).toList())
                .build());
        List<String> numbers = new ArrayList<>();
        List<String> words = new ArrayList<>();

        listener(commands).complete(discord.completion(alice, member, List.of("count"), List.of(),
                discord.option("number", OptionType.INTEGER, ""), numbers));
        listener(commands).complete(discord.completion(alice, member, List.of("count"),
                List.of(discord.option("number", OptionType.INTEGER, "1")),
                discord.option("word", OptionType.STRING, "w"), words));

        assertEquals(List.of("1", "3"), numbers);
        assertEquals(25, words.size());
        assertEquals("w0", words.getFirst());
    }

    @Test
    void aCommandOfAnotherListenerIsLeftAlone() {
        manager().register(command("ping").build());

        listener(manager()).run(discord.slash(alice, member, List.of("other"), List.of()));

        assertEquals(List.of(), discord.replies);
        assertEquals(List.of(), discord.deferrals);
    }

    @Test
    void aPlatformServesOneManager() {
        JdaPlatform platform = discord.platform().build();
        JdaCommands.builder(platform).build();

        assertThrows(IllegalStateException.class, () -> JdaCommands.builder(platform).build());
    }

    @Test
    void theCommandsAreSentOnlyWhenTheyChange() {
        manager().register(command("ping").description("Pong").build());
        assertEquals(1, discord.writes);
        assertEquals(1, discord.reads);

        // the bot restarts with the same commands
        CommandManager<JdaSender> restarted = manager();
        restarted.register(command("ping").description("Pong").build());
        assertEquals(1, discord.writes);
        assertEquals(2, discord.reads);

        restarted.register(command("pong").build());
        assertEquals(2, discord.writes);
        assertEquals(2, discord.reads);
        assertEquals(Set.of("ping", "pong"), discord.commands.keySet());

        restarted.unregisterAll();
        assertEquals(3, discord.writes);
        assertTrue(discord.commands.isEmpty());
    }
}
