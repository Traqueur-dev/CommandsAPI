package fr.traqueur.commands.brigadier;

import fr.traqueur.commands.brigadier.internal.BrigadierRegistrar;
import fr.traqueur.commands.spi.Addon;
import fr.traqueur.commands.spi.InstallContext;

import java.util.Objects;

/**
 * The addon that registers the commands as Brigadier nodes, on a platform that provides a
 * {@link BrigadierBridge}: Paper and Velocity.
 *
 * <pre>{@code
 * CommandManager<CommandSender> commands = BukkitCommands.builder(this)
 *         .install(Brigadier.addon())
 *         .build();
 * }</pre>
 *
 * <p>The commands are the same; only how they reach the host changes. See {@link MessageMode} for who checks the
 * arguments.</p>
 */
public final class Brigadier implements Addon {

    private final MessageMode mode;

    private Brigadier(MessageMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    /**
     * The addon in {@link MessageMode#STRICT}: typed nodes, checked by the client.
     *
     * @return the addon
     */
    public static Brigadier addon() {
        return addon(MessageMode.STRICT);
    }

    /**
     * The addon in a mode.
     *
     * @param mode who checks the arguments and the permissions
     * @return the addon
     */
    public static Brigadier addon(MessageMode mode) {
        return new Brigadier(mode);
    }

    @Override
    public String id() {
        return "brigadier";
    }

    /**
     * Replaces the registrar of the platform with one that builds Brigadier nodes.
     *
     * @throws IllegalStateException if the platform provides no {@link BrigadierBridge}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <S> void install(InstallContext<S> context) {
        BrigadierBridge<S, Object> bridge = context.capability(BrigadierBridge.class)
                .map(found -> (BrigadierBridge<S, Object>) found)
                .orElseThrow(() -> new IllegalStateException("The platform '" + context.platform().name()
                        + "' does not run Brigadier: it provides no " + BrigadierBridge.class.getName()));
        context.registrar(previous -> new BrigadierRegistrar<>(bridge, context.argumentTypes(), mode));
    }
}
