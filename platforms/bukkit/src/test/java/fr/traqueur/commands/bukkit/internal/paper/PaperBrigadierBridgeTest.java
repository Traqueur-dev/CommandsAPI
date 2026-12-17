package fr.traqueur.commands.bukkit.internal.paper;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.brigadier.Brigadier;
import fr.traqueur.commands.brigadier.BrigadierBridge;
import fr.traqueur.commands.bukkit.BukkitPlatform;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.message.MessageSource;
import fr.traqueur.commands.spi.Capabilities;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The Paper bridge with addon-brigadier, on MockBukkit. Paper's commands event is played by the test: each
 * {@link #paperBuildsItsTree()} gives the bridge a new registrar over a real Brigadier dispatcher, as a reload
 * does. The vanilla types of players and worlds need a server and are not covered here.
 */
class PaperBrigadierBridgeTest {

    private final List<Object> runs = new CopyOnWriteArrayList<>();
    private final List<String> warnings = new CopyOnWriteArrayList<>();
    private final List<String> handed = new ArrayList<>();
    private final Set<String> heldByOthers = new HashSet<>();
    private ServerMock server;
    private Plugin plugin;
    private Consumer<Commands> commandsEvent;
    private CommandDispatcher<CommandSourceStack> tree;
    private int refreshes;
    private CommandManager<CommandSender> commands;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin("TestPlugin");
        PlatformLogger logger = new PlatformLogger() {
            @Override
            public void warn(String message) {
                warnings.add(message);
            }

            @Override
            public void error(String message, Throwable cause) {
                warnings.add(message);
            }
        };
        PaperBrigadierBridge bridge = new PaperBrigadierBridge(plugin.getName(), logger, () -> refreshes++,
                type -> Optional.empty(), handler -> commandsEvent = handler);
        commands = CommandManager.builder(new PaperPlatform(new BukkitPlatform(plugin), bridge))
                .messages((key, locale) -> Optional.of(key.id()))
                .install(Brigadier.addon())
                .build();
    }

    @AfterEach
    void tearDown() {
        commands.unregisterAll();
        MockBukkit.unmock();
    }

    @Test
    void theCommandsOfOnEnableAreHandedWhenPaperBuildsItsTree() throws CommandSyntaxException {
        commands.register(Command.<CommandSender>named("heal").aliases("h").description("Heals")
                .argument("amount", ArgumentTypes.integer(1, 20))
                .executes(context -> runs.add(context.get("amount"))).build());
        assertNull(tree);

        paperBuildsItsTree();
        PlayerMock alice = server.addPlayer("Alice");
        tree.execute("heal 5", source(alice));

        assertEquals(List.of(5), runs);
        assertEquals(List.of("heal Heals [h]"), handed);
        assertThrows(CommandSyntaxException.class, () -> tree.execute("heal 30", source(alice)));
        assertEquals(List.of(), warnings);
    }

    @Test
    void aCommandIsHiddenFromTheSendersWhoCannotUseIt() {
        commands.register(Command.<CommandSender>named("admin").permission("test.admin")
                .executes(context -> runs.add("admin")).build());
        paperBuildsItsTree();
        PlayerMock guest = server.addPlayer("Guest");
        PlayerMock op = server.addPlayer("Op");
        op.addAttachment(plugin, "test.admin", true);

        assertFalse(node("admin").canUse(source(guest)));
        assertTrue(node("admin").canUse(source(op)));
    }

    @Test
    void aCommandRegisteredLaterAnswersAfterTheNextReload() throws CommandSyntaxException {
        paperBuildsItsTree();

        commands.register(Command.<CommandSender>named("late").executes(context -> runs.add("late")).build());

        assertNull(node("late"));
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains("/minecraft:reload"), warnings.getFirst());

        paperBuildsItsTree();
        tree.execute("late", source(server.getConsoleSender()));
        assertEquals(List.of("late"), runs);
    }

    @Test
    void anUnregisteredCommandIsHiddenUntilTheNextReload() {
        commands.register(Command.<CommandSender>named("spawn").executes(context -> runs.add("spawn")).build());
        paperBuildsItsTree();
        CommandSourceStack console = source(server.getConsoleSender());

        commands.unregister("spawn");
        assertFalse(node("spawn").canUse(console));
        assertThrows(CommandSyntaxException.class, () -> tree.execute("spawn", console));

        commands.register(Command.<CommandSender>named("spawn").executes(context -> runs.add("again")).build());
        assertTrue(node("spawn").canUse(console));
        assertEquals(List.of(), warnings);

        commands.unregister("spawn");
        paperBuildsItsTree();
        assertNull(node("spawn"));
    }

    @Test
    void aLabelAnotherCommandHoldsIsReported() {
        heldByOthers.add("spawn");
        commands.register(Command.<CommandSender>named("spawn").takeOverLabel()
                .executes(context -> runs.add("spawn")).build());

        paperBuildsItsTree();

        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains("'/testplugin:spawn'"), warnings.getFirst());
    }

    @Test
    void thePlayersReceiveTheTreeOnlyOncePaperHasIt() {
        commands.register(Command.<CommandSender>named("first").executes(context -> runs.add("first")).build());
        assertEquals(0, refreshes);

        paperBuildsItsTree();
        commands.unregister("first");

        assertEquals(1, refreshes);
    }

    @Test
    void theBukkitPlatformOffersTheBridgeOnPaper() {
        assertTrue(new BukkitPlatform(plugin).capabilities().has(BrigadierBridge.class));
    }

    /** Plays Paper's commands event: a new tree, as at startup or on a reload. */
    private void paperBuildsItsTree() {
        tree = new CommandDispatcher<>();
        handed.clear();
        Commands registrar = mock(Commands.class);
        when(registrar.register(any(), any(), anyCollection())).thenAnswer(invocation -> {
            LiteralCommandNode<CommandSourceStack> node = invocation.getArgument(0);
            String description = invocation.getArgument(1);
            Collection<String> aliases = invocation.getArgument(2);
            handed.add(node.getLiteral() + " " + description + " " + aliases);
            Set<String> labels = new HashSet<>();
            if (!heldByOthers.contains(node.getLiteral())) {
                tree.getRoot().addChild(node);
                labels.add(node.getLiteral());
            }
            return labels;
        });
        commandsEvent.accept(registrar);
    }

    private LiteralCommandNode<CommandSourceStack> node(String label) {
        return (LiteralCommandNode<CommandSourceStack>) tree.getRoot().getChild(label);
    }

    private static CommandSourceStack source(CommandSender sender) {
        CommandSourceStack source = mock(CommandSourceStack.class);
        when(source.getSender()).thenReturn(sender);
        return source;
    }

    /** The Bukkit platform, with the bridge of the test in place of the one Paper's event would feed. */
    private record PaperPlatform(BukkitPlatform bukkit, PaperBrigadierBridge bridge) implements Platform<CommandSender> {

        @Override
        public String name() {
            return bukkit.name();
        }

        @Override
        public Class<CommandSender> senderType() {
            return bukkit.senderType();
        }

        @Override
        public SenderAccess<CommandSender> senders() {
            return bukkit.senders();
        }

        @Override
        public MessageSink<CommandSender> messages() {
            return bukkit.messages();
        }

        @Override
        public CommandRegistrar<CommandSender> registrar() {
            return bukkit.registrar();
        }

        @Override
        public ExecutionScheduler scheduler() {
            return bukkit.scheduler();
        }

        @Override
        public PlatformLogger logger() {
            return bukkit.logger();
        }

        @Override
        public void contribute(ArgumentTypeRegistry<CommandSender> types) {
            bukkit.contribute(types);
        }

        @Override
        public MessageSource texts() {
            return bukkit.texts();
        }

        @Override
        public Capabilities capabilities() {
            return Capabilities.builder().provide(BrigadierBridge.class, () -> bridge).build();
        }
    }
}
