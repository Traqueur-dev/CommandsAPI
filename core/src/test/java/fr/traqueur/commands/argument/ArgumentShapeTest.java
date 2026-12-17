package fr.traqueur.commands.argument;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ArgumentShapeTest {

    @Test
    void shapesWithoutValueAreSingletons() {
        assertSame(ArgumentShape.word(), ArgumentShape.word());
        assertSame(ArgumentShape.greedy(), ArgumentShape.greedy());
        assertSame(ArgumentShape.bool(), ArgumentShape.bool());
    }

    @Test
    void unboundedNumbersCoverTheWholeRange() {
        assertEquals(new ArgumentShape.IntegerRange(Long.MIN_VALUE, Long.MAX_VALUE), ArgumentShape.integer());
        assertEquals(new ArgumentShape.DecimalRange(-Double.MAX_VALUE, Double.MAX_VALUE), ArgumentShape.decimal());
    }

    @Test
    void invalidShapesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> ArgumentShape.integer(2, 1));
        assertThrows(IllegalArgumentException.class, () -> ArgumentShape.decimal(2, 1));
        assertThrows(IllegalArgumentException.class, () -> ArgumentShape.choice(List.of()));
        assertThrows(IllegalArgumentException.class, () -> ArgumentShape.custom(" "));
    }

    @Test
    void choiceKeepsACopyOfItsValues() {
        List<String> values = new ArrayList<>(List.of("a", "b"));
        ArgumentShape.Choice choice = (ArgumentShape.Choice) ArgumentShape.choice(values);
        values.add("c");
        assertEquals(List.of("a", "b"), choice.values());
        assertThrows(UnsupportedOperationException.class, () -> choice.values().add("d"));
    }
}
