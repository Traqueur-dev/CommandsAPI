package fr.traqueur.commands.annotations;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.requirement.Requirement;
import fr.traqueur.commands.suggestion.Suggestion;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Commands written as annotated methods, run through a manager. */
class AnnotationsTest {

    private static final List<String> RUNS = new CopyOnWriteArrayList<>();

    private final TestServer server = new TestServer();
    private final Annotations<Sender> annotations = Annotations.of(server.commands);
    private final Sender console = new Sender.Console();

    AnnotationsTest() {
        RUNS.clear();
    }

    enum Mode { CREATIVE, SURVIVAL }

    @Command("shop")
    @Description("Opens the shop")
    @Alias("store")
    static final class ShopCommand {

        @Execute
        void open(Sender sender) {
            RUNS.add("open " + sender.name());
        }

        @Subcommand("give")
        @Permission("shop.give")
        void give(Sender sender, @Suggest("items") String item, @Range(min = 1, max = 64) @Default("1") int amount) {
            RUNS.add("give " + item + " " + amount);
        }

        @Subcommand("admin reset")
        @Permission("shop.admin")
        void reset(Sender sender, CommandContext<Sender> context) {
            RUNS.add("reset by " + context.sender().name());
        }

        List<String> items(Sender sender, String input) {
            return List.of("apple", "apricot", "bread");
        }
    }

    @Test
    void aClassIsARootCommandWithItsSubcommands() {
        List<CommandNode<Sender>> nodes = annotations.register(new ShopCommand());

        server.run(console, "shop");
        server.run(console, "store give apple");
        server.run(console, "shop give bread 12");
        server.run(console, "shop admin reset");

        assertEquals(List.of("open console", "give apple 1", "give bread 12", "reset by console"), RUNS);
        CommandNode<Sender> shop = nodes.getFirst();
        assertEquals("Opens the shop", shop.description());
        assertEquals(List.of("store"), shop.aliases());
    }

    @Test
    void theAnnotationsBecomeChecksOfTheCommand() {
        annotations.register(new ShopCommand());
        Sender guest = new Sender.Player("guest");

        server.run(guest, "shop give apple");
        server.run(console, "shop give apple 65");
        server.run(console, "shop admin");

        assertEquals(List.of(), RUNS);
        assertEquals(List.of(MessageKeys.NO_PERMISSION.id()), guest.received);
        assertEquals(List.of(MessageKeys.ARGUMENT_NUMBER_TOO_LARGE.id(), MessageKeys.USAGE.id()), console.received);
    }

    @Test
    void theSuggestionsComeFromTheNamedMethod() {
        annotations.register(new ShopCommand());

        assertEquals(List.of("apple", "apricot"), server.suggest(console, "shop give ap"));
    }

    static final class Standalone {

        @Command("heal")
        @Permission("heal.use")
        void heal(Sender.Player sender, Optional<Integer> amount) {
            RUNS.add("heal " + sender.name() + " " + amount.map(String::valueOf).orElse("all"));
        }

        @Command("say")
        void say(Sender sender, Mode mode, @Greedy String message) {
            RUNS.add(mode + ": " + message);
        }

        @Command("ping")
        void ping(Sender sender, @Suggest("hosts") @Arg(value = "host", description = "The host") String target) {
            RUNS.add("ping " + target);
        }

        static List<Suggestion> hosts() {
            return List.of(Suggestion.of("localhost"));
        }
    }

    @Test
    void eachMethodOfAClassWithoutCommandIsACommand() {
        annotations.register(new Standalone());
        Sender alice = new Sender.Player("alice", "heal.use");

        server.run(alice, "heal");
        server.run(alice, "heal 5");
        server.run(console, "heal");
        server.run(console, "say creative hello brave world");
        server.run(console, "ping example.org");

        assertEquals(List.of("heal alice all", "heal alice 5", "CREATIVE: hello brave world", "ping example.org"), RUNS);
        assertEquals(List.of(MessageKeys.WRONG_SENDER.id()), console.received);
        assertEquals(List.of("localhost"), server.suggest(console, "ping "));
        assertEquals("The host", server.commands.commands().stream().filter(node -> node.name().equals("ping"))
                .findFirst().orElseThrow().parameters().getFirst().description());
    }

    static class Maintenance implements Requirement<Sender> {
        static boolean on;

        @Override
        public boolean test(Sender sender) {
            return !on;
        }
    }

    record Profile(String owner) {
    }

    static final class Services {

        @Command("profile")
        @Requires(Maintenance.class)
        void profile(Sender sender, Profile profile, CommandContext<Sender> context) {
            RUNS.add(profile.owner() + " " + context.label());
        }
    }

    @Test
    void injectorsAndRequirementsComeFromThePlugin() {
        annotations.injector(Profile.class, context -> new Profile("profile of " + context.sender().name()))
                .register(new Services());

        server.run(console, "profile");
        Maintenance.on = true;
        server.run(console, "profile");
        Maintenance.on = false;

        assertEquals(List.of("profile of console profile"), RUNS);
        assertEquals(List.of(MessageKeys.REQUIREMENT_FAILED.id()), console.received);
    }

    @Test
    void aRequirementInstanceGivenByThePluginIsUsed() {
        annotations.injector(Profile.class, context -> new Profile("someone"))
                .requirement(Maintenance.class, new Maintenance() {
                    @Override
                    public boolean test(Sender sender) {
                        return false;
                    }
                }).register(new Services());

        server.run(console, "profile");

        assertEquals(List.of(), RUNS);
    }

    static final class Failing {
        static final IllegalStateException FAILURE = new IllegalStateException("broken");

        @Command("broken")
        void broken(Sender sender) {
            throw FAILURE;
        }
    }

    @Test
    void anExceptionOfTheMethodIsTheFailureOfTheCommandUnwrapped() {
        annotations.register(new Failing());

        server.run(console, "broken");

        assertEquals(List.of(MessageKeys.EXECUTION_FAILED.id()), console.received);
        assertEquals(1, server.errors.size());
        assertSame(Failing.FAILURE, server.errors.getFirst());
    }

    @Test
    void theRegisteredCommandsAreReturned() {
        List<CommandNode<Sender>> nodes = annotations.register(new Standalone(), new ShopCommand());

        assertEquals(List.of("heal", "ping", "say", "shop"), nodes.stream().map(CommandNode::name).toList());
        assertInstanceOf(CommandNode.class, nodes.getFirst());
        assertSame(nodes.size(), server.commands.commands().size());
    }
}
