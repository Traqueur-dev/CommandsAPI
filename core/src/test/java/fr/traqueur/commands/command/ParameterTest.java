package fr.traqueur.commands.command;

import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.metadata.MetadataKey;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParameterTest {

    @Test
    void aRequiredParameterHasNoDefaultValue() {
        Parameter<String> name = Parameter.required("name", String.class);
        assertEquals("name", name.name());
        assertEquals(String.class, name.type());
        assertFalse(name.isOptional());
        assertEquals(Optional.empty(), name.defaultValue());
        assertEquals(Optional.empty(), name.argumentType());
        assertEquals("<name:String>", name.toString());
    }

    @Test
    void anExplicitArgumentTypeGivesTheClass() {
        Parameter<Integer> amount = Parameter.optional("amount", ArgumentTypes.integer(1, 64), 1);
        assertEquals(Integer.class, amount.type());
        assertTrue(amount.isOptional());
        assertEquals(Optional.of(1), amount.defaultValue());
        assertTrue(amount.argumentType().isPresent());
        assertEquals("[amount:Integer]", amount.toString());
    }

    @Test
    void aPrimitiveParameterAcceptsItsWrapperAsDefaultValue() {
        assertEquals(Optional.of(3), Parameter.optional("count", int.class, 3).defaultValue());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void theDefaultValueMustHaveTheTypeOfTheParameter() {
        Class raw = int.class;
        assertThrows(IllegalArgumentException.class, () -> Parameter.optional("count", raw, "lots"));
    }

    @Test
    void aNameIsOneWord() {
        assertThrows(IllegalArgumentException.class, () -> Parameter.required("two words", String.class));
        assertThrows(IllegalArgumentException.class, () -> Parameter.required("", String.class));
    }

    @Test
    void withersReturnCopies() {
        MetadataKey<String> key = MetadataKey.of("test.key", String.class);
        Parameter<String> base = Parameter.required("message", String.class);
        Parameter<String> changed = base.asGreedy().withDescription("The message").withMetadata(key, "v");
        assertFalse(base.isGreedy());
        assertEquals("", base.description());
        assertTrue(base.metadata().isEmpty());
        assertTrue(changed.isGreedy());
        assertEquals("The message", changed.description());
        assertEquals(Optional.of("v"), changed.metadata().get(key));
        assertEquals("<message:String...>", changed.toString());
    }
}
