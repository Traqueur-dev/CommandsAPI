package fr.traqueur.commands.argument;

import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.message.MessageKey;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

class ArgumentTypesTest {

    private static final Object SENDER = new Object();

    enum Mode { CREATIVE, SURVIVAL }

    static <T> T value(ArgumentType<Object, T> type, String input) {
        ParseResult<T> result = type.parse(SENDER, input);
        if (result instanceof ParseResult.Success<T> success) {
            return success.value();
        }
        return fail("'" + input + "' was not parsed: " + result);
    }

    static Message failure(ArgumentType<Object, ?> type, String input) {
        return assertInstanceOf(ParseResult.Failure.class, type.parse(SENDER, input), input).reason();
    }

    static void assertFailure(ArgumentType<Object, ?> type, String input, MessageKey key, Map<String, String> values) {
        Message message = failure(type, input);
        assertEquals(key, message.key());
        assertEquals(values, message.values());
    }

    @Nested
    class Numbers {

        @Test
        void integerParsesWholeNumbers() {
            assertEquals(42, value(ArgumentTypes.integer(), "42"));
            assertEquals(-7, value(ArgumentTypes.integer(), " -7 "));
            assertFailure(ArgumentTypes.integer(), "4.2", MessageKeys.ARGUMENT_INTEGER_INVALID, Map.of("input", "4.2"));
            assertFailure(ArgumentTypes.integer(), "abc", MessageKeys.ARGUMENT_INTEGER_INVALID, Map.of("input", "abc"));
        }

        @Test
        void integerRefusesValuesOutsideItsBounds() {
            ArgumentType<Object, Integer> amount = ArgumentTypes.integer(1, 64);
            assertEquals(1, value(amount, "1"));
            assertEquals(64, value(amount, "64"));
            assertFailure(amount, "0", MessageKeys.ARGUMENT_NUMBER_TOO_SMALL, Map.of("input", "0", "min", "1"));
            assertFailure(amount, "65", MessageKeys.ARGUMENT_NUMBER_TOO_LARGE, Map.of("input", "65", "max", "64"));
            assertEquals(ArgumentShape.integer(1, 64), amount.shape());
        }

        @Test
        void integerRefusesWhatDoesNotFitAnInt() {
            assertEquals(MessageKeys.ARGUMENT_NUMBER_TOO_LARGE, failure(ArgumentTypes.integer(), "2147483648").key());
            assertEquals(MessageKeys.ARGUMENT_INTEGER_INVALID, failure(ArgumentTypes.integer(), "99999999999999999999").key());
        }

        @Test
        void longNumberParsesLongs() {
            assertEquals(5_000_000_000L, value(ArgumentTypes.longNumber(), "5000000000"));
            assertEquals(ArgumentShape.integer(), ArgumentTypes.longNumber().shape());
        }

        @Test
        void decimalParsesFiniteNumbersOnly() {
            assertEquals(2.5, value(ArgumentTypes.decimal(), "2.5"));
            assertEquals(MessageKeys.ARGUMENT_DECIMAL_INVALID, failure(ArgumentTypes.decimal(), "NaN").key());
            assertEquals(MessageKeys.ARGUMENT_DECIMAL_INVALID, failure(ArgumentTypes.decimal(), "Infinity").key());
            assertEquals(MessageKeys.ARGUMENT_DECIMAL_INVALID, failure(ArgumentTypes.decimal(), "x").key());
            assertEquals(MessageKeys.ARGUMENT_NUMBER_TOO_SMALL, failure(ArgumentTypes.decimal(0, 1), "-0.1").key());
            assertEquals(ArgumentShape.decimal(0, 1), ArgumentTypes.decimal(0, 1).shape());
        }

        @Test
        void floatNumberProducesFloats() {
            assertEquals(1.5f, value(ArgumentTypes.floatNumber(), "1.5"));
        }

        @Test
        void boundsMustBeOrdered() {
            assertThrows(IllegalArgumentException.class, () -> ArgumentTypes.integer(5, 1));
            assertThrows(IllegalArgumentException.class, () -> ArgumentTypes.decimal(1, 0));
            assertThrows(IllegalArgumentException.class, () -> ArgumentTypes.decimal(Double.NaN, 1));
        }
    }

    @Nested
    class Text {

        @Test
        void wordAndGreedyKeepTheInputAndDescribeTheirShape() {
            assertEquals("hello world", value(ArgumentTypes.greedyString(), "hello world"));
            assertEquals(ArgumentShape.word(), ArgumentTypes.word().shape());
            assertEquals(ArgumentShape.greedy(), ArgumentTypes.greedyString().shape());
        }

        @Test
        void choiceIgnoresCaseAndReturnsTheDeclaredValue() {
            ArgumentType<Object, String> color = ArgumentTypes.choice("Red", "Green");
            assertEquals("Red", value(color, "red"));
            assertFailure(color, "blue", MessageKeys.ARGUMENT_CHOICE_INVALID, Map.of("input", "blue", "choices", "Red, Green"));
            assertEquals(List.of(Suggestion.of("Red"), Suggestion.of("Green")), color.suggest(SENDER, ""));
            assertEquals(ArgumentShape.choice(List.of("Red", "Green")), color.shape());
        }
    }

    @Nested
    class Others {

        @ParameterizedTest
        @ValueSource(strings = {"true", "TRUE", "True"})
        void boolAcceptsTrueIgnoringCase(String input) {
            assertEquals(true, value(ArgumentTypes.bool(), input));
        }

        @Test
        void boolRefusesAnythingElse() {
            assertEquals(false, value(ArgumentTypes.bool(), "false"));
            assertFailure(ArgumentTypes.bool(), "yes", MessageKeys.ARGUMENT_BOOLEAN_INVALID, Map.of("input", "yes"));
            assertEquals(ArgumentShape.bool(), ArgumentTypes.bool().shape());
        }

        @Test
        void uuidAcceptsTheCanonicalFormOnly() {
            UUID uuid = UUID.randomUUID();
            assertEquals(uuid, value(ArgumentTypes.uuid(), uuid.toString()));
            assertEquals(uuid, value(ArgumentTypes.uuid(), uuid.toString().toUpperCase()));
            assertFailure(ArgumentTypes.uuid(), "1-1-1-1-1", MessageKeys.ARGUMENT_UUID_INVALID, Map.of("input", "1-1-1-1-1"));
        }

        @Test
        void durationAddsItsParts() {
            assertEquals(Duration.ofMinutes(90), value(ArgumentTypes.duration(), "1h30m"));
            assertEquals(Duration.ofDays(9), value(ArgumentTypes.duration(), "1w2d"));
            assertEquals(Duration.ofMillis(1500), value(ArgumentTypes.duration(), "1s500ms"));
            assertEquals(Duration.ofSeconds(10), value(ArgumentTypes.duration(), "10S"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "10", "1x", "h", "1h 30m", "-1h", "99999999999999999999d", "9999999999999999w"})
        void durationRefusesWhatIsNotADuration(String input) {
            assertEquals(MessageKeys.ARGUMENT_DURATION_INVALID, failure(ArgumentTypes.duration(), input).key());
        }

        @Test
        void enumerationIgnoresCaseAndProposesLowerCaseNames() {
            ArgumentType<Object, Mode> mode = ArgumentTypes.enumeration(Mode.class);
            assertEquals(Mode.CREATIVE, value(mode, "creative"));
            assertEquals(Mode.SURVIVAL, value(mode, "Survival"));
            assertFailure(mode, "spectator", MessageKeys.ARGUMENT_CHOICE_INVALID,
                    Map.of("input", "spectator", "choices", "creative, survival"));
            assertEquals(List.of(Suggestion.of("creative"), Suggestion.of("survival")), mode.suggest(SENDER, "c"));
            assertEquals(ArgumentShape.choice(List.of("creative", "survival")), mode.shape());
        }
    }
}
