package fr.traqueur.commands.message;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MessageKeyTest {

    @Test
    void aMessageCarriesItsKeyAndItsValuesInOrder() {
        Message message = MessageKeys.ARGUMENT_NUMBER_TOO_LARGE.with("input", 65).with("max", 64);
        assertEquals(MessageKeys.ARGUMENT_NUMBER_TOO_LARGE, message.key());
        assertEquals(Map.of("input", "65", "max", "64"), message.values());
        assertEquals(List.of("input", "max"), List.copyOf(message.values().keySet()));
    }

    @Test
    void withReturnsANewMessage() {
        Message base = MessageKey.of("test.key").message();
        Message more = base.with("a", "b");
        assertEquals(Map.of(), base.values());
        assertEquals(Map.of("a", "b"), more.values());
        assertThrows(UnsupportedOperationException.class, () -> more.values().put("c", "d"));
    }

    @Test
    void aKeyIsOneWord() {
        assertThrows(IllegalArgumentException.class, () -> MessageKey.of(""));
        assertThrows(IllegalArgumentException.class, () -> MessageKey.of("two words"));
        assertEquals(MessageKey.of("a.b"), MessageKey.of("a.b"));
    }
}
