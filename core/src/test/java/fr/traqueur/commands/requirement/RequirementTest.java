package fr.traqueur.commands.requirement;

import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.message.MessageKey;
import fr.traqueur.commands.message.MessageKeys;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequirementTest {

    private static final Message NOT_POSITIVE = MessageKey.of("test.not-positive").message();
    private static final Message NOT_EVEN = MessageKey.of("test.not-even").message();

    private final Requirement<Integer> positive = Requirement.of(n -> n > 0, NOT_POSITIVE);
    private final Requirement<Integer> even = Requirement.of(n -> n % 2 == 0, NOT_EVEN);

    static final class InCombat implements Requirement<Integer> {
        @Override
        public boolean test(Integer sender) {
            return false;
        }
    }

    @Test
    void theDefaultFailureNamesTheRequirement() {
        Message failure = new InCombat().failure(1);
        assertEquals(MessageKeys.REQUIREMENT_FAILED, failure.key());
        assertEquals("InCombat", failure.values().get("requirement"));
    }

    @Test
    void aLambdaHasAGenericName() {
        Requirement<Integer> lambda = sender -> true;
        assertEquals("requirement", lambda.name());
        assertEquals("requirement", positive.name());
    }

    @Test
    void andFailsWithTheFirstRequirementNotMet() {
        Requirement<Integer> both = positive.and(even);
        assertTrue(both.test(2));
        assertFalse(both.test(-2));
        assertEquals(NOT_POSITIVE, both.failure(-2));
        assertFalse(both.test(3));
        assertEquals(NOT_EVEN, both.failure(3));
    }

    @Test
    void orIsMetByEitherRequirement() {
        Requirement<Integer> either = positive.or(even);
        assertTrue(either.test(3));
        assertTrue(either.test(-2));
        assertFalse(either.test(-3));
        assertEquals(NOT_POSITIVE, either.failure(-3));
    }

    @Test
    void negateUsesItsOwnFailure() {
        Message positiveRefused = MessageKey.of("test.positive").message();
        Requirement<Integer> notPositive = positive.negate(positiveRefused);
        assertTrue(notPositive.test(-1));
        assertFalse(notPositive.test(1));
        assertEquals(positiveRefused, notPositive.failure(1));
    }
}
