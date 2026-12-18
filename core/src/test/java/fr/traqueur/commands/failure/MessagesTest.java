package fr.traqueur.commands.failure;

import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.message.MessageKey;
import fr.traqueur.commands.message.MessageKeys;
import fr.traqueur.commands.message.MessageRenderer;
import fr.traqueur.commands.message.MessageSource;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagesTest {

    private static final CommandNode<Object> NODE = Command.named("x").executes(context -> {
    }).build();

    @Test
    void fillReplacesKnownPlaceholdersAndKeepsTheOthers() {
        assertEquals("5 is too large: the maximum is {max}.",
                MessageRenderer.fill("{input} is too large: the maximum is {max}.", Map.of("input", "5")));
        assertEquals("no placeholder", MessageRenderer.fill("no placeholder", Map.of()));
        assertEquals("open { only", MessageRenderer.fill("open { only", Map.of()));
        assertEquals("a-b", MessageRenderer.fill("{x}-{y}", Map.of("x", "a", "y", "b")));
    }

    @Test
    void everyCoreKeyHasADefaultText() throws IllegalAccessException {
        for (var field : MessageKeys.class.getFields()) {
            MessageKey key = (MessageKey) field.get(null);
            assertTrue(MessageSource.defaults().text(key, Locale.ROOT).isPresent(), key.id());
        }
    }

    @Test
    void orElseAsksTheNextSource() {
        MessageSource first = MessageSource.of(Map.of("a", "first"));
        MessageSource combined = first.orElse(MessageSource.of(Map.of("a", "second", "b", "second")));
        assertEquals(Optional.of("first"), combined.text(MessageKey.of("a"), Locale.ROOT));
        assertEquals(Optional.of("second"), combined.text(MessageKey.of("b"), Locale.ROOT));
        assertEquals(Optional.empty(), combined.text(MessageKey.of("c"), Locale.ROOT));
    }

    @Test
    void theDefaultHandlerGivesTheKeyOfEachFailure() {
        FailureHandler<Object> handler = FailureHandler.defaults();
        assertEquals(MessageKeys.WRONG_SENDER.with("sender", "player"),
                handler.handle(null, new CommandFailure.WrongSender(NODE, String.class, "player")).orElseThrow());
        assertEquals(MessageKeys.USAGE.with("usage", "/x"),
                handler.handle(null, new CommandFailure.Usage(NODE, "/x")).orElseThrow());
        assertEquals(MessageKeys.EXECUTION_FAILED.message(),
                handler.handle(null, new CommandFailure.ExecutionFailed(NODE, new RuntimeException())).orElseThrow());
    }

    @Test
    void onReplacesOneTypeOfFailure() {
        FailureHandler<Object> handler = FailureHandler.defaults()
                .on(CommandFailure.Usage.class, (sender, usage) -> Optional.empty());
        assertEquals(Optional.empty(), handler.handle(null, new CommandFailure.Usage(NODE, "/x")));
        assertTrue(handler.handle(null, new CommandFailure.NoPermission(NODE, "p")).isPresent());
    }
}
