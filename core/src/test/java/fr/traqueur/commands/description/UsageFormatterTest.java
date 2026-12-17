package fr.traqueur.commands.description;

import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.CommandExecutor;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.Parameter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UsageFormatterTest {

    private static final CommandExecutor<Object> NOTHING = context -> {
    };

    @Test
    void writesRequiredOptionalAndGreedyParameters() {
        CommandNode<Object> mail = Command.named("mail")
                .argument("to", String.class)
                .argument(Parameter.optional("subject", String.class))
                .executes(NOTHING).build();
        CommandNode<Object> say = Command.named("say")
                .argument(Parameter.required("text", String.class).asGreedy()).executes(NOTHING).build();

        assertEquals("/mail <to> [subject]", UsageFormatter.usage(List.of("mail"), mail));
        assertEquals("/broadcast say <text...>", UsageFormatter.usage(List.of("broadcast", "say"), say));
    }

    @Test
    void listsSubcommands() {
        CommandNode<Object> home = Command.named("home")
                .subcommand(Command.named("set").executes(NOTHING))
                .subcommand(Command.named("delete").executes(NOTHING)).build();
        CommandNode<Object> shop = Command.named("shop").executes(NOTHING)
                .subcommand(Command.named("buy").executes(NOTHING)).build();

        assertEquals("/home <set|delete>", UsageFormatter.usage(List.of("home"), home));
        assertEquals("/shop [buy]", UsageFormatter.usage(List.of("shop"), shop));
    }

    @Test
    void aWrittenUsageWins() {
        CommandNode<Object> node = Command.named("x").usage("/x <anything>").executes(NOTHING).build();
        assertEquals("/x <anything>", UsageFormatter.usage(List.of("x"), node));
    }

    @Test
    void describesACommandTree() {
        CommandNode<Object> shop = Command.named("shop").description("The shop").permission("shop.use")
                .subcommand(Command.named("buy").argument(Parameter.required("item", String.class).withDescription("What"))
                        .executes(NOTHING)).build();

        CommandDescription description = CommandDescription.of(shop);

        assertEquals("shop", description.path());
        assertEquals("/shop <buy>", description.usage());
        assertEquals(Optional.of("shop.use"), description.permission());
        CommandDescription buy = description.children().getFirst();
        assertEquals("shop buy", buy.path());
        assertEquals("/shop buy <item>", buy.usage());
        assertEquals(List.of(new ParameterDescription("item", "String", false, false, "What")), buy.parameters());
    }
}
