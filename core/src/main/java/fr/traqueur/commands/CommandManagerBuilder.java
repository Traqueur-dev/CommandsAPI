package fr.traqueur.commands;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.failure.FailureHandler;
import fr.traqueur.commands.internal.dispatch.DefaultDispatcher;
import fr.traqueur.commands.internal.dispatch.FailureReporter;
import fr.traqueur.commands.internal.message.MessageService;
import fr.traqueur.commands.internal.registry.CommandRegistry;
import fr.traqueur.commands.message.MessageRenderer;
import fr.traqueur.commands.message.MessageSource;
import fr.traqueur.commands.spi.Addon;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.InstallContext;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Builds a {@link CommandManager}: addons, messages and argument types are given once, before the first
 * command is registered.
 * <pre>{@code
 * CommandManager<CommandSender> commands = CommandManager.builder(platform)
 *     .install(someAddon)
 *     .messages(MessageSource.of(Map.of("command.no-permission", "Not allowed.")))
 *     .build();
 * }</pre>
 *
 * @param <S> the type of the sender
 */
public final class CommandManagerBuilder<S> {

    private final Platform<S> platform;
    private final List<Addon> addons = new ArrayList<>();
    private final List<Registration<S, ?>> argumentTypes = new ArrayList<>();
    private MessageSource messages;
    private MessageRenderer<S> renderer;
    private FailureHandler<S> failures = FailureHandler.defaults();

    CommandManagerBuilder(Platform<S> platform) {
        this.platform = Objects.requireNonNull(platform, "platform");
    }

    /**
     * Installs an addon. Addons are installed in the order given, after the argument types of the platform.
     *
     * @param addon the addon
     * @return this builder
     */
    public CommandManagerBuilder<S> install(Addon addon) {
        addons.add(Objects.requireNonNull(addon, "addon"));
        return this;
    }

    /**
     * Gives the texts of the plugin, asked before those of the addons, of the platform and of the core.
     *
     * @param messages the texts
     * @return this builder
     */
    public CommandManagerBuilder<S> messages(MessageSource messages) {
        this.messages = Objects.requireNonNull(messages, "messages");
        return this;
    }

    /**
     * Sets how messages are rendered, replacing the renderer of an addon.
     *
     * @param renderer the renderer
     * @return this builder
     */
    public CommandManagerBuilder<S> renderer(MessageRenderer<S> renderer) {
        this.renderer = Objects.requireNonNull(renderer, "renderer");
        return this;
    }

    /**
     * Sets which message is sent for each failure.
     *
     * @param failures the handler, usually built on {@link FailureHandler#defaults()}
     * @return this builder
     */
    public CommandManagerBuilder<S> failures(FailureHandler<S> failures) {
        this.failures = Objects.requireNonNull(failures, "failures");
        return this;
    }

    /**
     * Registers an argument type by class, after those of the platform and of the addons.
     *
     * @param type         the class of the values
     * @param argumentType the argument type
     * @param <T>          the type of the values
     * @return this builder
     */
    public <T> CommandManagerBuilder<S> argumentType(Class<T> type, ArgumentType<S, ? extends T> argumentType) {
        argumentTypes.add(new Registration<>(Objects.requireNonNull(type, "type"),
                Objects.requireNonNull(argumentType, "argumentType")));
        return this;
    }

    /**
     * Builds the manager: the platform contributes its argument types, then each addon is installed.
     *
     * @return the manager
     * @throws IllegalStateException if the same addon is installed twice
     */
    public CommandManager<S> build() {
        ArgumentTypeRegistry<S> types = ArgumentTypeRegistry.withDefaults();
        platform.contribute(types);
        Installation installation = new Installation(types);
        Set<String> installed = new HashSet<>();
        for (Addon addon : addons) {
            if (!installed.add(addon.id())) {
                throw new IllegalStateException("The addon '" + addon.id() + "' is installed twice");
            }
            addon.install(installation);
        }
        argumentTypes.forEach(registration -> registration.applyTo(types));

        MessageSource source = (messages == null ? installation.messages : messages.orElse(installation.messages))
                .orElse(platform.texts())
                .orElse(MessageSource.defaults());
        MessageService<S> messageService = new MessageService<>(source,
                renderer != null ? renderer : installation.renderer, installation.sink, platform.senders(),
                platform.logger());
        CommandRegistry<S> registry = new CommandRegistry<>();
        DefaultDispatcher<S> dispatcher = new DefaultDispatcher<>(registry, platform.senders(), platform.scheduler(),
                new FailureReporter<>(failures, messageService, platform.logger()), platform.logger());
        return new CommandManager<>(platform, types, registry, installation.registrar, dispatcher);
    }

    private record Registration<S, T>(Class<T> type, ArgumentType<S, ? extends T> argumentType) {
        void applyTo(ArgumentTypeRegistry<S> registry) {
            registry.register(type, argumentType);
        }
    }

    private final class Installation implements InstallContext<S> {

        private final ArgumentTypeRegistry<S> types;
        private CommandRegistrar<S> registrar = platform.registrar();
        private MessageRenderer<S> renderer = MessageRenderer.plain();
        private MessageSink<S> sink = platform.messages();
        private MessageSource messages = (key, locale) -> java.util.Optional.empty();

        private Installation(ArgumentTypeRegistry<S> types) {
            this.types = types;
        }

        @Override
        public Platform<S> platform() {
            return platform;
        }

        @Override
        public ArgumentTypeRegistry<S> argumentTypes() {
            return types;
        }

        @Override
        public void registrar(UnaryOperator<CommandRegistrar<S>> replacement) {
            registrar = Objects.requireNonNull(replacement.apply(registrar), "registrar");
        }

        @Override
        public void renderer(MessageRenderer<S> renderer) {
            this.renderer = Objects.requireNonNull(renderer, "renderer");
        }

        @Override
        public void sink(UnaryOperator<MessageSink<S>> replacement) {
            sink = Objects.requireNonNull(replacement.apply(sink), "sink");
        }

        @Override
        public void messages(MessageSource source) {
            messages = messages.orElse(Objects.requireNonNull(source, "source"));
        }
    }
}
