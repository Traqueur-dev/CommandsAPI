package fr.traqueur.commands.command;

import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.suggestion.SuggestionProvider;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandDefinitionTest {

    static final List<String> RUNS = new ArrayList<>();

    static final class GiveCommand extends CommandDefinition<String> {
        private final Parameter<String> target = required("target", String.class);
        private final Parameter<Integer> amount = optional("amount", ArgumentTypes.integer(1, 64), 1);

        GiveCommand() {
            super("give");
            aliases("donner");
            description("Gives diamonds");
            permission("shop.give");
            suggests(target, SuggestionProvider.of("alice"));
            subcommand(new GiveAllCommand());
        }

        @Override
        protected void execute(CommandContext<String> context) {
            RUNS.add(context.sender() + " gives " + context.get(amount) + " to " + context.get(target));
        }
    }

    static final class GiveAllCommand extends CommandDefinition<String> {
        private final Parameter<String> reason = greedy("reason");

        GiveAllCommand() {
            super("all");
        }

        @Override
        protected void execute(CommandContext<String> context) {
            RUNS.add("all: " + context.get(reason));
        }
    }

    static final class AdminCommand extends CommandDefinition<String> {
        AdminCommand() {
            super("admin");
            subcommand(Command.<String>named("reload").executes(context -> RUNS.add("reload")).build());
        }
    }

    static final class EmptyCommand extends CommandDefinition<String> {
        EmptyCommand() {
            super("empty");
        }
    }

    abstract static class LoggedCommand extends CommandDefinition<String> {
        LoggedCommand(String name) {
            super(name);
        }

        @Override
        protected void execute(CommandContext<String> context) {
            RUNS.add("logged " + context.command().name());
        }
    }

    static final class PingCommand extends LoggedCommand {
        PingCommand() {
            super("ping");
        }
    }

    @Test
    void buildsTheSameNodeAsTheBuilder() throws Exception {
        RUNS.clear();
        CommandNode<String> give = new GiveCommand().toNode();

        assertEquals("give", give.name());
        assertEquals(List.of("donner"), give.aliases());
        assertEquals(Optional.of("shop.give"), give.permission());
        assertEquals(List.of("target", "amount"), give.parameters().stream().map(Parameter::name).toList());
        assertTrue(give.suggestions("target").isPresent());
        assertTrue(give.isExecutable());

        CommandNode<String> all = give.child("all").orElseThrow();
        assertTrue(all.parameters().getFirst().isGreedy());

        give.executor().orElseThrow().execute(new TestContext<>("console", give, Map.of("target", "bob")));
        all.executor().orElseThrow().execute(new TestContext<>("console", all, Map.of("reason", "a gift for all")));
        assertEquals(List.of("console gives 1 to bob", "all: a gift for all"), RUNS);
    }

    @Test
    void aCommandThatDoesNotOverrideExecuteOnlyGroupsSubcommands() {
        CommandNode<String> admin = new AdminCommand().toNode();
        assertFalse(admin.isExecutable());
        assertEquals("reload", admin.children().getFirst().name());
    }

    @Test
    void anInheritedExecuteCounts() throws Exception {
        RUNS.clear();
        CommandNode<String> ping = new PingCommand().toNode();
        assertTrue(ping.isExecutable());
        ping.executor().orElseThrow().execute(new TestContext<>("console", ping, Map.of()));
        assertEquals(List.of("logged ping"), RUNS);
    }

    @Test
    void aCommandWithoutExecuteNorSubcommandIsRefused() {
        InvalidCommandException error = assertThrows(InvalidCommandException.class, () -> new EmptyCommand().toNode());
        assertEquals("Command 'empty': it has neither an executor nor subcommands", error.getMessage());
    }

    @Test
    void buildingTwiceGivesTheSameCommand() {
        GiveCommand definition = new GiveCommand();
        CommandNode<String> first = definition.toNode();
        CommandNode<String> second = definition.toNode();
        assertEquals(first.labels(), second.labels());
        assertEquals(first.parameters(), second.parameters());
        assertEquals(1, second.children().size());
    }
}
