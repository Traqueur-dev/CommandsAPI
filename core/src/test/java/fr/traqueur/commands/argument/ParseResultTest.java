package fr.traqueur.commands.argument;

import fr.traqueur.commands.message.MessageKeys;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParseResultTest {

    @Test
    void mapTransformsASuccess() {
        ParseResult<Integer> result = ParseResult.success(2);
        assertTrue(result.isSuccess());
        assertEquals(ParseResult.success("2"), result.map(String::valueOf));
    }

    @Test
    void mapKeepsAFailure() {
        ParseResult<Integer> result = ParseResult.failure(MessageKeys.ARGUMENT_INVALID, "x");
        assertFalse(result.isSuccess());
        ParseResult<String> mapped = result.map(String::valueOf);
        assertEquals(Map.of("input", "x"), ((ParseResult.Failure<String>) mapped).reason().values());
    }

    @Test
    void aSuccessHasAValue() {
        assertThrows(NullPointerException.class, () -> ParseResult.success(null));
    }
}
