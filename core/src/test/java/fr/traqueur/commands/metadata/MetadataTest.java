package fr.traqueur.commands.metadata;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetadataTest {

    private static final MetadataKey<String> CATEGORY = MetadataKey.of("help.category", String.class);
    private static final MetadataKey<Integer> COOLDOWN = MetadataKey.of("test.cooldown", Integer.class);

    @Test
    void withReturnsANewSetAndLeavesTheOriginal() {
        Metadata empty = Metadata.empty();
        Metadata one = empty.with(CATEGORY, "admin");
        assertTrue(empty.isEmpty());
        assertEquals(Optional.of("admin"), one.get(CATEGORY));
        assertEquals(Optional.empty(), one.get(COOLDOWN));
        assertEquals(5, one.getOrDefault(COOLDOWN, 5));
    }

    @Test
    void aValueReplacesThePreviousOneAndKeysKeepTheirOrder() {
        Metadata metadata = Metadata.empty().with(CATEGORY, "a").with(COOLDOWN, 3).with(CATEGORY, "b");
        assertEquals(Optional.of("b"), metadata.get(CATEGORY));
        assertEquals(List.of(CATEGORY, COOLDOWN), List.copyOf(metadata.keys()));
        assertTrue(metadata.has(COOLDOWN));
    }

    @Test
    void keysAreEqualByIdentifier() {
        assertEquals(CATEGORY, MetadataKey.of("help.category", String.class));
        assertNotEquals(CATEGORY, COOLDOWN);
        assertThrows(IllegalArgumentException.class, () -> MetadataKey.of("", String.class));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void aValueMustHaveTheTypeOfItsKey() {
        MetadataKey raw = COOLDOWN;
        assertThrows(ClassCastException.class, () -> Metadata.empty().with(raw, "three"));
    }

    @Test
    void theEmptySetIsShared() {
        assertSame(Metadata.empty(), Metadata.empty());
        assertFalse(Metadata.empty().has(CATEGORY));
    }
}
