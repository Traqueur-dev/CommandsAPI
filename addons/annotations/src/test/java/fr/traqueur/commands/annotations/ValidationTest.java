package fr.traqueur.commands.annotations;

import fr.traqueur.commands.command.InvalidCommandException;
import fr.traqueur.commands.requirement.Requirement;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every mistake is refused when the commands are registered, with the method and the parameter at fault. */
class ValidationTest {

    private final TestServer server = new TestServer();
    private final Annotations<Sender> annotations = Annotations.of(server.commands);

    private String refused(Object container) {
        InvalidCommandException error = assertThrows(InvalidCommandException.class, () -> annotations.register(container));
        return error.getMessage();
    }

    private static void assertMentions(String message, String... parts) {
        for (String part : parts) {
            assertTrue(message.contains(part), () -> "'" + part + "' is not in: " + message);
        }
    }

    record Unknown(String value) {
    }

    static final class UnknownType {
        @Command("find")
        void find(Sender sender, Unknown what) {
        }
    }

    @Test
    void aTypeWithoutArgumentType() {
        assertMentions(refused(new UnknownType()), "Command 'find'", "UnknownType#find(Sender, Unknown)",
                "parameter 'what'", "no argument type reads a Unknown");
    }

    static final class BadDefault {
        @Command("give")
        void give(Sender sender, @Default("lots") int amount) {
        }
    }

    @Test
    void aDefaultTheTypeCannotRead() {
        assertMentions(refused(new BadDefault()), "BadDefault#give(Sender, int)", "parameter 'amount'",
                "@Default(\"lots\") is not a valid Integer");
    }

    static final class GreedyNotLast {
        @Command("say")
        void say(Sender sender, @Greedy String message, int times) {
        }
    }

    @Test
    void aGreedyArgumentBeforeAnother() {
        assertMentions(refused(new GreedyNotLast()), "parameter 'message'", "the last argument");
    }

    static final class GreedyNotString {
        @Command("say")
        void say(Sender sender, @Greedy int times) {
        }
    }

    @Test
    void aGreedyArgumentThatIsNotAString() {
        assertMentions(refused(new GreedyNotString()), "parameter 'times'", "@Greedy is for a String");
    }

    static final class RequiredAfterOptional {
        @Command("tp")
        void tp(Sender sender, Optional<Integer> x, int y) {
        }
    }

    @Test
    void aRequiredArgumentAfterAnOptionalOne() {
        assertMentions(refused(new RequiredAfterOptional()), "parameter 'y'", "cannot follow the optional 'x'");
    }

    static final class MissingSuggestion {
        @Command("kit")
        void kit(Sender sender, @Suggest("kits") String name) {
        }
    }

    @Test
    void aSuggestionMethodThatDoesNotExist() {
        assertMentions(refused(new MissingSuggestion()), "parameter 'name'", "@Suggest(\"kits\") names no method");
    }

    static final class WrongSuggestion {
        @Command("kit")
        void kit(Sender sender, @Suggest("kits") String name) {
        }

        String kits(Sender sender) {
            return "starter";
        }
    }

    @Test
    void aSuggestionMethodWithTheWrongReturnType() {
        assertMentions(refused(new WrongSuggestion()), "WrongSuggestion#kits(Sender)", "returns a List<String>");
    }

    static final class NoSender {
        @Command("ping")
        void ping() {
        }
    }

    static final class NotASender {
        @Command("ping")
        void ping(String host) {
        }
    }

    @Test
    void theFirstParameterIsTheSender() {
        assertMentions(refused(new NoSender()), "NoSender#ping()", "the first parameter is the sender");
        assertMentions(refused(new NotASender()), "a String is not a Sender");
    }

    @Command("shop")
    static final class NarrowRootWithSubcommands {
        @Execute
        void open(Sender.Player sender) {
        }

        @Subcommand("reload")
        void reload(Sender sender) {
        }
    }

    @Test
    void aSenderNarrowedAboveSubcommands() {
        assertMentions(refused(new NarrowRootWithSubcommands()), "NarrowRootWithSubcommands#open(Player)",
                "would also restrict the subcommands");
    }

    @Command("shop")
    static final class DuplicatePath {
        @Subcommand("give")
        void give(Sender sender) {
        }

        @Subcommand("give ")
        void giveAgain(Sender sender) {
        }
    }

    @Test
    void twoMethodsForOnePath() {
        assertMentions(refused(new DuplicatePath()), "Command 'shop give'", "is also run by");
    }

    @Command("shop")
    static final class AnnotationOnExecute {
        @Execute
        @Permission("shop.use")
        void open(Sender sender) {
        }
    }

    @Test
    void aCommandLevelAnnotationOnExecute() {
        assertMentions(refused(new AnnotationOnExecute()), "@Permission of the command goes on the class");
    }

    @Command("shop")
    static final class TakeOverOnSubcommand {
        @Subcommand("give")
        @TakeOver
        void give(Sender sender) {
        }
    }

    @Test
    void takeOverOnASubcommand() {
        assertMentions(refused(new TakeOverOnSubcommand()), "@TakeOver is for a root command");
    }

    @Command("empty")
    static final class Empty {
    }

    static final class Nothing {
        void helper() {
        }
    }

    static final class SubcommandWithoutCommand {
        @Subcommand("give")
        void give(Sender sender) {
        }
    }

    @Test
    void aClassWithoutCommands() {
        assertMentions(refused(new Empty()), "neither an @Execute nor a @Subcommand");
        assertMentions(refused(new Nothing()), "neither the class nor a method is annotated with @Command");
        assertMentions(refused(new SubcommandWithoutCommand()), "belong to a class annotated with @Command");
    }

    static final class TwoWords {
        @Command("give all")
        void give(Sender sender) {
        }
    }

    @Test
    void aCommandNameOfTwoWords() {
        assertMentions(refused(new TwoWords()), "one word, not 'give all'");
    }

    static final class Needy implements Requirement<Sender> {
        Needy(String reason) {
        }

        @Override
        public boolean test(Sender sender) {
            return true;
        }
    }

    static final class NeedyCommand {
        @Command("needy")
        @Requires(Needy.class)
        void needy(Sender sender) {
        }
    }

    @Test
    void aRequirementThatCannotBeCreated() {
        assertMentions(refused(new NeedyCommand()), "@Requires(Needy.class) cannot be created");
    }

    static final class BadRange {
        @Command("speed")
        void speed(Sender sender, @Range(min = 0.5, max = 2) int value) {
        }
    }

    static final class RangeOnText {
        @Command("speed")
        void speed(Sender sender, @Range(max = 2) String value) {
        }
    }

    @Test
    void aRangeThatDoesNotFitTheType() {
        assertMentions(refused(new BadRange()), "@Range bound 0.5 is not a whole number");
        assertMentions(refused(new RangeOnText()), "@Range is for an int, a long or a double");
    }

    static final class Good {
        @Command("good")
        void good(Sender sender) {
        }
    }

    @Test
    void nothingIsRegisteredWhenOneCommandIsWrong() {
        assertThrows(InvalidCommandException.class, () -> annotations.register(new Good(), new UnknownType()));

        assertEquals(List.of(), server.commands.commands());
    }

    @Test
    void aCommandAlreadyRegisteredIsRefused() {
        annotations.register(new Good());

        assertMentions(refused(new Good()), "Command 'good'", "already registered");
        assertEquals(1, server.commands.commands().size());
    }
}
