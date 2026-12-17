package fr.traqueur.commands.velocity;

import com.velocitypowered.api.command.Command;
import com.velocitypowered.api.command.CommandSource;
import fr.traqueur.commands.CommandManagerBuilder;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.tck.PlatformTck;
import fr.traqueur.commands.tck.TckHarness;
import org.junit.jupiter.api.AfterEach;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The platform suite through the proxy's command manager. */
class VelocityPlatformTckTest extends PlatformTck<CommandSource> {

    private Proxy proxy;

    @AfterEach
    void stopProxy() {
        proxy.pool.shutdownNow();
    }

    /**
     * Configures the manager of each scenario.
     *
     * @param builder the builder of the manager
     * @return the builder
     */
    protected CommandManagerBuilder<CommandSource> configure(CommandManagerBuilder<CommandSource> builder) {
        return builder;
    }

    @Override
    protected TckHarness<CommandSource> createHarness() {
        proxy = new Proxy();
        VelocityPlatform platform = proxy.platform();
        Map<String, Command> foreign = new HashMap<>();
        return new TckHarness<>() {
            @Override
            public Platform<CommandSource> platform() {
                return platform;
            }

            @Override
            public CommandSource player(String name, String... permissions) {
                return new TestSource.Player(Set.of(permissions));
            }

            @Override
            public CommandSource console() {
                return new TestSource.Console();
            }

            @Override
            public Class<? extends CommandSource> playerType() {
                return TestSource.Player.class;
            }

            @Override
            public List<String> messages(CommandSource sender) {
                return ((TestSource) sender).messages();
            }

            @Override
            public void execute(CommandSource sender, String commandLine) {
                proxy.execute(sender, commandLine);
            }

            @Override
            public List<String> suggest(CommandSource sender, String commandLine) {
                return proxy.commands.offerSuggestions(sender, commandLine).join();
            }

            @Override
            public boolean isRegistered(String label) {
                return proxy.commands.hasCommand(label);
            }

            @Override
            public void registerForeignCommand(String label) {
                foreign.put(label, proxy.registerForeign(label));
            }

            @Override
            public boolean runsForeignCommand(String label) {
                return foreign.containsKey(label) && proxy.commands.runs(label, foreign.get(label));
            }

            @Override
            public CommandManagerBuilder<CommandSource> configure(CommandManagerBuilder<CommandSource> builder) {
                return VelocityPlatformTckTest.this.configure(builder);
            }

            @Override
            public boolean restoresTakenLabels() {
                return false;
            }

            @Override
            public void awaitAsync() {
                proxy.awaitAsync();
            }
        };
    }
}
