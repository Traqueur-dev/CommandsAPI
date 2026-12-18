package fr.traqueur.commands.argument;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArgumentTypeRegistryTest {

    enum Color { RED }

    record Point(int x, int y) {
    }

    private final ArgumentTypeRegistry<Object> registry = ArgumentTypeRegistry.withDefaults();

    @Test
    void knowsTheTypesOfTheCore() {
        for (Class<?> type : new Class<?>[]{String.class, Integer.class, Long.class, Double.class, Float.class,
                Boolean.class, UUID.class, Duration.class}) {
            assertEquals(type, registry.find(type).orElseThrow().valueType(), type.getName());
        }
    }

    @Test
    void resolvesPrimitivesToTheirWrapper() {
        assertSame(registry.find(Integer.class).orElseThrow(), registry.find(int.class).orElseThrow());
        assertSame(registry.find(Boolean.class).orElseThrow(), registry.find(boolean.class).orElseThrow());
    }

    @Test
    void resolvesEveryEnumOnceAndKeepsIt() {
        ArgumentType<Object, ? extends Color> color = registry.find(Color.class).orElseThrow();
        assertEquals(Color.class, color.valueType());
        assertSame(color, registry.find(Color.class).orElseThrow());
    }

    @Test
    void registersAndReplacesTypes() {
        assertFalse(registry.supports(Point.class));
        ArgumentType<Object, Point> origin = new ArgumentType<>() {
            @Override
            public Class<Point> valueType() {
                return Point.class;
            }

            @Override
            public ParseResult<Point> parse(Object sender, String input) {
                return ParseResult.success(new Point(0, 0));
            }
        };
        registry.register(Point.class, origin);
        assertTrue(registry.supports(Point.class));
        assertSame(origin, registry.find(Point.class).orElseThrow());

        ArgumentType<Object, String> lower = ArgumentTypes.choice("a");
        registry.register(String.class, lower);
        assertSame(lower, registry.find(String.class).orElseThrow());
    }

    @Test
    void refusesPrimitiveClasses() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> registry.register(int.class, ArgumentTypes.integer()));
        assertTrue(error.getMessage().contains("Integer"), error.getMessage());
    }

    @Test
    void eachRegistryHasItsOwnTypes() {
        registry.register(String.class, ArgumentTypes.greedyString());
        assertEquals(ArgumentShape.word(), ArgumentTypeRegistry.withDefaults().find(String.class).orElseThrow().shape());
    }
}
