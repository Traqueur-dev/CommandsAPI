package fr.traqueur.commands.spi;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CapabilitiesTest {

    interface Bridge {
        String name();
    }

    interface Other {
    }

    @Test
    void aCapabilityIsCreatedOnceWhenFirstAskedFor() {
        AtomicInteger created = new AtomicInteger();
        Capabilities capabilities = Capabilities.builder()
                .provide(Bridge.class.getName(), () -> {
                    created.incrementAndGet();
                    return (Bridge) () -> "paper";
                })
                .build();

        assertTrue(capabilities.has(Bridge.class));
        assertEquals(0, created.get());
        Bridge bridge = capabilities.get(Bridge.class).orElseThrow();
        assertEquals("paper", bridge.name());
        assertSame(bridge, capabilities.get(Bridge.class).orElseThrow());
        assertEquals(1, created.get());
    }

    @Test
    void anAbsentCapabilityIsEmpty() {
        assertEquals(Optional.empty(), Capabilities.none().get(Bridge.class));
        assertFalse(Capabilities.none().has(Bridge.class));
    }

    @Test
    void aFactoryOfTheWrongTypeIsReported() {
        Capabilities capabilities = Capabilities.builder().provide(Bridge.class.getName(), () -> new Other() {
        }).build();
        assertThrows(IllegalStateException.class, () -> capabilities.get(Bridge.class));
    }
}
