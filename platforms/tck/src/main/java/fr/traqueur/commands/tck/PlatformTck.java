package fr.traqueur.commands.tck;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.CommandBuilder;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.message.MessageKey;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.suggestion.SuggestionProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The scenarios every platform must pass, so that a command behaves the same everywhere.
 * <p>
 * Extend this class in the tests of a platform and return a new harness from {@link #createHarness()}. The
 * manager of each test sends the identifier of each message key as its text, such as
 * {@code "command.no-permission"}, so that the scenarios check which message the sender received.
 * </p>
 *
 * @param <S> the type of the sender
 */
public abstract class PlatformTck<S> {

    private static final MessageKey DENIED = MessageKey.of("tck.denied");

    /** What the commands of a scenario did, in order. */
    protected final List<String> runs = new CopyOnWriteArrayList<>();

    /** The harness of the current scenario. */
    protected TckHarness<S> harness;

    /** The manager of the current scenario. */
    protected CommandManager<S> commands;

    /**
     * Creates the suite.
     */
    protected PlatformTck() {
    }

    /**
     * Creates a harness for one scenario.
     *
     * @return a new harness
     */
    protected abstract TckHarness<S> createHarness();

    /**
     * Creates the harness and the manager of a scenario.
     */
    @BeforeEach
    protected void setUpManager() {
        harness = createHarness();
        commands = harness.configure(CommandManager.builder(harness.platform())
                        .messages((key, locale) -> Optional.of(key.id())))
                .build();
    }

    /**
     * Unregisters the commands of a scenario.
     */
    @AfterEach
    protected void tearDownManager() {
        commands.unregisterAll();
    }

    private CommandBuilder<S> command(String name) {
        return Command.<S>named(name).executes(context -> runs.add(context.command().name()));
    }

    @Test
    void aRegisteredCommandRunsWithItsArguments() {
        commands.register(Command.<S>named("give")
                .argument("target", String.class)
                .argument("amount", int.class)
                .executes(context -> {
                    int amount = context.get("amount");
                    runs.add(context.get("target") + " x" + (amount + 1));
                })
                .build());
        assertTrue(harness.isRegistered("give"));

        S player = harness.player("alice");
        harness.execute(player, "give bob 2");

        assertEquals(List.of("bob x3"), runs);
        assertEquals(List.of(), harness.messages(player));
    }

    @Test
    void anAliasRunsTheCommand() {
        commands.register(command("teleport").aliases("tp").build());
        harness.execute(harness.console(), "tp");
        assertEquals(List.of("teleport"), runs);
    }

    @Test
    void aSubcommandRunsInPlaceOfItsParent() {
        commands.register(Command.<S>named("home")
                .subcommand(command("set").aliases("create"))
                .subcommand(command("delete"))
                .build());
        S player = harness.player("alice");

        harness.execute(player, "home create");
        harness.execute(player, "home DELETE");

        assertEquals(List.of("set", "delete"), runs);
    }

    @Test
    void aGroupWithoutSubcommandShowsItsUsage() {
        commands.register(Command.<S>named("home").subcommand(command("set")).build());
        S player = harness.player("alice");

        harness.execute(player, "home");
        harness.execute(player, "home unknown");

        assertEquals(List.of(), runs);
        assertEquals(List.of(MessageKeys.USAGE.id(), MessageKeys.USAGE.id()), harness.messages(player));
    }

    @Test
    void aSenderWithoutThePermissionIsRefused() {
        commands.register(command("ban").permission("tck.ban").build());
        S guest = harness.player("guest");
        S moderator = harness.player("moderator", "tck.ban");

        harness.execute(guest, "ban");
        harness.execute(moderator, "ban");

        assertEquals(List.of("ban"), runs);
        assertEquals(List.of(MessageKeys.NO_PERMISSION.id()), harness.messages(guest));
    }

    @Test
    void theParentPermissionGuardsItsSubcommands() {
        commands.register(Command.<S>named("admin").permission("tck.admin").subcommand(command("reload")).build());
        S guest = harness.player("guest");

        harness.execute(guest, "admin reload");

        assertEquals(List.of(), runs);
        assertEquals(List.of(MessageKeys.NO_PERMISSION.id()), harness.messages(guest));
    }

    @Test
    void aRequirementNotMetIsRefusedWithItsMessage() {
        commands.register(command("fly").requires(Requirement.of(sender -> false, DENIED.message())).build());
        S player = harness.player("alice");

        harness.execute(player, "fly");

        assertEquals(List.of(), runs);
        assertEquals(List.of(DENIED.id()), harness.messages(player));
    }

    @Test
    void aCommandForPlayersRefusesTheConsole() {
        commands.register(command("heal").senderType(harness.playerType()).build());
        S console = harness.console();

        harness.execute(console, "heal");
        harness.execute(harness.player("alice"), "heal");

        assertEquals(List.of("heal"), runs);
        assertEquals(List.of(MessageKeys.WRONG_SENDER.id()), harness.messages(console));
    }

    @Test
    void anInvalidArgumentGivesTheMessageOfItsType() {
        commands.register(command("give").argument("amount", ArgumentTypes.integer(1, 64)).build());
        S player = harness.player("alice");

        harness.execute(player, "give lots");
        harness.execute(player, "give 65");

        assertEquals(List.of(), runs);
        assertEquals(List.of(MessageKeys.ARGUMENT_INTEGER_INVALID.id(), MessageKeys.ARGUMENT_NUMBER_TOO_LARGE.id()),
                harness.messages(player));
    }

    @Test
    void missingOrExtraArgumentsShowTheUsage() {
        commands.register(command("give").argument("target", String.class).build());
        S player = harness.player("alice");

        harness.execute(player, "give");
        harness.execute(player, "give bob extra");

        assertEquals(List.of(), runs);
        assertEquals(List.of(MessageKeys.USAGE.id(), MessageKeys.USAGE.id()), harness.messages(player));
    }

    @Test
    void anOptionalArgumentLeftOutTakesItsDefaultValue() {
        commands.register(Command.<S>named("give")
                .argument(Parameter.optional("amount", int.class, 1))
                .executes(context -> runs.add("amount " + context.get("amount")))
                .build());

        harness.execute(harness.console(), "give");
        harness.execute(harness.console(), "give 5");

        assertEquals(List.of("amount 1", "amount 5"), runs);
    }

    @Test
    void aGreedyArgumentReceivesTheRestOfTheLine() {
        commands.register(Command.<S>named("say")
                .argument(Parameter.required("text", String.class).asGreedy())
                .executes(context -> runs.add(context.get("text")))
                .build());

        harness.execute(harness.console(), "say hello the world");

        assertEquals(List.of("hello the world"), runs);
    }

    @Test
    void anExceptionInTheCommandIsReportedToTheSender() {
        commands.register(Command.<S>named("crash").executes(context -> {
            throw new IllegalStateException("expected by the test");
        }).build());
        S player = harness.player("alice");

        harness.execute(player, "crash");

        assertEquals(List.of(MessageKeys.EXECUTION_FAILED.id()), harness.messages(player));
    }

    @Test
    void anAsynchronousCommandRuns() throws InterruptedException {
        commands.register(command("backup").async().build());

        harness.execute(harness.console(), "backup");
        harness.awaitAsync();

        assertEquals(List.of("backup"), runs);
    }

    private CommandNode<S> shop() {
        return Command.<S>named("shop")
                .subcommand(command("buy")
                        .argument("item", String.class)
                        .suggests("item", SuggestionProvider.of("apple", "apricot", "bread")))
                .subcommand(command("bank"))
                .subcommand(command("admin").permission("tck.admin"))
                .build();
    }

    @Test
    void suggestionsGiveTheVisibleSubcommands() {
        assumeTrue(harness.completesSubcommands(), "the host completes the subcommands itself");
        commands.register(shop());
        S player = harness.player("alice");

        // A host may sort the suggestions, as Brigadier does: their order is its own.
        assertEquals(Set.of("buy", "bank"), Set.copyOf(harness.suggest(player, "shop b")));
        assertEquals(2, harness.suggest(player, "shop b").size());
        assertEquals(Set.of("buy", "bank"), Set.copyOf(harness.suggest(player, "shop ")));
        assertEquals(2, harness.suggest(player, "shop ").size());
        assertEquals(List.of("admin"), harness.suggest(harness.player("op", "tck.admin"), "shop a"));
    }

    @Test
    void suggestionsGiveTheArgumentValues() {
        commands.register(shop());

        assertEquals(List.of("apple", "apricot"), harness.suggest(harness.player("alice"), "shop buy ap"));
    }

    @Test
    void unregisteringRemovesTheCommandFromTheHost() {
        commands.register(command("first").build());
        commands.register(command("second").aliases("2nd").build());

        assertTrue(commands.unregister("first"));
        assertFalse(harness.isRegistered("first"));
        assertTrue(harness.isRegistered("second"));

        commands.unregisterAll();
        assertFalse(harness.isRegistered("second"));
        assertFalse(harness.isRegistered("2nd"));
        assertTrue(commands.commands().isEmpty());
    }

    @Test
    void aTakenLabelIsGivenBackOnUnregister() {
        assumeTrue(harness.hasForeignCommands(), "the host has no commands but the manager's");
        harness.registerForeignCommand("spawn");
        commands.register(command("spawn").takeOverLabel().build());

        harness.execute(harness.console(), "spawn");
        assertEquals(List.of("spawn"), runs);
        assertFalse(harness.runsForeignCommand("spawn"));

        commands.unregister("spawn");
        if (harness.restoresTakenLabels()) {
            assertTrue(harness.runsForeignCommand("spawn"));
        } else {
            assertFalse(harness.isRegistered("spawn"));
        }
    }

    @Test
    void aLabelInUseIsKeptByDefault() {
        assumeTrue(harness.hasForeignCommands(), "the host has no commands but the manager's");
        harness.registerForeignCommand("spawn");
        commands.register(command("spawn").build());

        assertTrue(harness.runsForeignCommand("spawn"));
        commands.unregister("spawn");
        assertTrue(harness.runsForeignCommand("spawn"));
    }

    @Test
    void aReplacedCommandRunsItsNewVersion() {
        commands.register(Command.<S>named("motd").executes(context -> runs.add("old")).build());
        commands.replace(Command.<S>named("motd").executes(context -> runs.add("new")).build());

        harness.execute(harness.console(), "motd");

        assertEquals(List.of("new"), runs);
        assertEquals(1, commands.commands().size());
    }
}
