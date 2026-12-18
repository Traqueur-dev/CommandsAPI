package fr.traqueur.commands.command;

import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.message.MessageKey;
import fr.traqueur.commands.metadata.MetadataKey;
import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.suggestion.SuggestionProvider;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandBuilderTest {

    interface Sender {
    }

    interface PlayerSender extends Sender {
    }

    private static final CommandExecutor<Sender> NOTHING = context -> {
    };

    private static CommandBuilder<Sender> command(String name) {
        return Command.<Sender>named(name).executes(NOTHING);
    }

    private static void assertInvalid(String expected, CommandBuilder<Sender> builder) {
        InvalidCommandException error = assertThrows(InvalidCommandException.class, builder::build);
        assertEquals(expected, error.getMessage());
    }

    @Test
    void buildsEveryPartOfTheCommand() throws Exception {
        MetadataKey<String> category = MetadataKey.of("help.category", String.class);
        Requirement<Sender> requirement = Requirement.of(s -> true, MessageKey.of("test.never").message());
        SuggestionProvider<Sender> vips = SuggestionProvider.of("alice", "bob");
        List<Object> received = new ArrayList<>();

        CommandNode<Sender> give = Command.<Sender>named("give")
                .aliases("donner", "g")
                .description("Gives diamonds")
                .usage("/give <target> [amount]")
                .permission("shop.give")
                .requires(requirement)
                .senderType(PlayerSender.class)
                .argument("target", String.class)
                .argument(Parameter.optional("amount", ArgumentTypes.integer(1, 64), 1))
                .suggests("target", vips)
                .async()
                .metadata(category, "shop")
                .executes(context -> received.add(context.get("target")))
                .build();

        assertEquals("give", give.name());
        assertEquals(List.of("donner", "g"), give.aliases());
        assertEquals(List.of("give", "donner", "g"), give.labels());
        assertTrue(give.isNamed("DONNER"));
        assertEquals("Gives diamonds", give.description());
        assertEquals(Optional.of("/give <target> [amount]"), give.usage());
        assertEquals(Optional.of("shop.give"), give.permission());
        assertEquals(List.of(requirement), give.requirements());
        assertEquals(Optional.of(PlayerSender.class), give.senderType());
        assertEquals(List.of("target", "amount"), give.parameters().stream().map(Parameter::name).toList());
        assertEquals(Optional.of(vips), give.suggestions("target"));
        assertEquals(Optional.empty(), give.suggestions("amount"));
        assertTrue(give.isAsync());
        assertEquals(Optional.of("shop"), give.metadata().get(category));
        assertTrue(give.isExecutable());
        assertTrue(give.parameter("amount").isPresent());

        give.executor().orElseThrow().execute(new TestContext<>(new Sender() {
        }, give, Map.of("target", "alice")));
        assertEquals(List.of("alice"), received);
    }

    @Test
    void aCommandWithoutOptionsHasDefaults() {
        CommandNode<Sender> node = command("ping").build();
        assertEquals("", node.description());
        assertEquals(Optional.empty(), node.usage());
        assertEquals(Optional.empty(), node.permission());
        assertEquals(Optional.empty(), node.senderType());
        assertFalse(node.isAsync());
        assertTrue(node.metadata().isEmpty());
        assertTrue(node.children().isEmpty());
    }

    @Test
    void theNodeDoesNotChangeWithTheBuilder() {
        CommandBuilder<Sender> builder = command("ping");
        CommandNode<Sender> first = builder.build();
        builder.aliases("p").argument("x", String.class);
        CommandNode<Sender> second = builder.build();

        assertNotSame(first, second);
        assertEquals(List.of(), first.aliases());
        assertEquals(List.of(), first.parameters());
        assertEquals(List.of("p"), second.aliases());
        assertThrows(UnsupportedOperationException.class, () -> second.aliases().add("q"));
        assertThrows(UnsupportedOperationException.class, () -> second.parameters().clear());
    }

    @Test
    void subcommandsAreFoundByNameOrAliasIgnoringCase() {
        CommandNode<Sender> home = Command.<Sender>named("home")
                .subcommand(command("set").aliases("create"))
                .subcommand(command("delete").build())
                .build();

        assertFalse(home.isExecutable());
        assertEquals(List.of("set", "delete"), home.children().stream().map(CommandNode::name).toList());
        assertEquals("set", home.child("CREATE").orElseThrow().name());
        assertEquals("delete", home.child("delete").orElseThrow().name());
        assertEquals(Optional.empty(), home.child("unknown"));
    }

    @Test
    void namesAreOneWord() {
        assertThrows(IllegalArgumentException.class, () -> Command.named("two words"));
        assertThrows(IllegalArgumentException.class, () -> Command.named(""));
        assertThrows(IllegalArgumentException.class, () -> command("ping").aliases("p q"));
        assertThrows(IllegalArgumentException.class, () -> command("ping").permission(" "));
    }

    @Test
    void aCommandDoesSomething() {
        assertInvalid("Command 'empty': it has neither an executor nor subcommands", Command.named("empty"));
    }

    @Test
    void labelsAreUnique() {
        assertInvalid("Command 'ping': the label 'PING' is given twice", command("ping").aliases("PING"));
        assertInvalid("Command 'ping': the label 'p' is given twice", command("ping").aliases("p", "p"));
        assertInvalid("Command 'home': the subcommands 'set' and 'create' both use the label 'set'",
                command("home").subcommand(command("set")).subcommand(command("create").aliases("set")));
    }

    @Test
    void parametersAreConsistent() {
        assertInvalid("Command 'tp': two parameters are named 'x'",
                command("tp").argument("x", int.class).argument("x", int.class));
        assertInvalid("Command 'tp': the required parameter 'y' follows the optional parameter 'x'",
                command("tp").argument(Parameter.optional("x", int.class)).argument("y", int.class));
        assertInvalid("Command 'say': the greedy parameter 'text' must be the last one",
                command("say").argument(Parameter.required("text", String.class).asGreedy()).argument("to", String.class));
        assertInvalid("Command 'say': suggestions are given for 'to', which is not a parameter",
                command("say").argument("text", String.class).suggests("to", SuggestionProvider.of("a")));
    }

    @Test
    void anErrorInASubcommandGivesItsPath() {
        UnaryOperator<CommandBuilder<Sender>> broken = builder -> builder.argument(Parameter.optional("a", int.class))
                .argument("b", int.class);
        assertInvalid("Command 'shop admin reset': the required parameter 'b' follows the optional parameter 'a'",
                Command.<Sender>named("shop").subcommand(Command.<Sender>named("admin")
                        .subcommand(broken.apply(command("reset")))));
    }
}
