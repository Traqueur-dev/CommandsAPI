package fr.traqueur.commands.adventure;

import fr.traqueur.commands.adventure.internal.AudienceSink;
import fr.traqueur.commands.adventure.internal.MiniMessageRenderer;
import fr.traqueur.commands.spi.Addon;
import fr.traqueur.commands.spi.InstallContext;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.Objects;
import java.util.Optional;

/**
 * Renders the messages as Adventure components, written in MiniMessage: {@code <red>No permission.</red>}.
 * <p>
 * The values of a message, such as what the sender typed, are inserted as text: their tags are escaped. The
 * components go to the sender's audience, which the platform provides as an {@link AudienceProvider}. On a
 * platform that does not, such as Spigot, a warning is logged and the senders receive the plain text.
 * </p>
 */
public final class Adventure implements Addon {

    private final MiniMessage miniMessage;

    private Adventure(MiniMessage miniMessage) {
        this.miniMessage = miniMessage;
    }

    /**
     * Creates the addon with the default MiniMessage parser.
     *
     * @return the addon
     */
    public static Adventure miniMessage() {
        return miniMessage(MiniMessage.miniMessage());
    }

    /**
     * Creates the addon with a MiniMessage parser of the plugin, for instance with its own tags.
     *
     * @param miniMessage the parser
     * @return the addon
     */
    public static Adventure miniMessage(MiniMessage miniMessage) {
        return new Adventure(Objects.requireNonNull(miniMessage, "miniMessage"));
    }

    @Override
    public String id() {
        return "adventure";
    }

    @Override
    @SuppressWarnings("unchecked")
    public <S> void install(InstallContext<S> context) {
        context.renderer(new MiniMessageRenderer<>(miniMessage));
        Optional<AudienceProvider<S>> audiences = context.capability(AudienceProvider.class).map(found -> (AudienceProvider<S>) found);
        if (audiences.isEmpty()) {
            context.platform().logger().warn("The platform '" + context.platform().name() + "' provides no"
                    + " AudienceProvider: the messages are sent as plain text.");
            return;
        }
        context.sink(previous -> new AudienceSink<>(audiences.get(), previous));
    }
}
