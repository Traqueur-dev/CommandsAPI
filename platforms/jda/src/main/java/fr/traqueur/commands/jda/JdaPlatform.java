package fr.traqueur.commands.jda;

import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.jda.internal.CommandStore;
import fr.traqueur.commands.jda.internal.CommandSync;
import fr.traqueur.commands.jda.internal.Deferral;
import fr.traqueur.commands.jda.internal.DiscordPermissions;
import fr.traqueur.commands.jda.internal.InteractionListener;
import fr.traqueur.commands.jda.internal.JdaCommandStore;
import fr.traqueur.commands.jda.internal.NativeType;
import fr.traqueur.commands.jda.internal.Replies;
import fr.traqueur.commands.jda.internal.SlashRegistrar;
import fr.traqueur.commands.jda.internal.SlashSchema;
import fr.traqueur.commands.message.MessageSource;
import fr.traqueur.commands.spi.CommandRegistrar;
import fr.traqueur.commands.spi.ExecutionScheduler;
import fr.traqueur.commands.spi.MessageSink;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.spi.SenderAccess;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * The Discord platform: the commands are slash commands of a bot, global or for one guild.
 *
 * <p>The commands go to Discord in one request, a moment after the last registration, and only if they changed:
 * a bot that restarts with the same commands sends nothing. The manager owns every slash command of its scope,
 * and removes the others; the commands of the context menus are kept. Discord nests subcommands two levels deep,
 * and runs only the subcommands of a command that has some.</p>
 *
 * <p>An asynchronous command runs on a pool of virtual threads, once its answer is deferred: it then has fifteen
 * minutes to reply, instead of three seconds. The messages of the library are ephemeral.</p>
 *
 * <p>Most bots do not use this class: {@link JdaCommands} creates the command manager.</p>
 */
public final class JdaPlatform implements Platform<JdaSender> {

    private static final MessageSource TEXTS = MessageSource.of(JdaMessageKeys.TEXTS);

    private final PlatformLogger logger;
    private final JdaPermissions permissions;
    private final Executor executor;
    private final SlashRegistrar registrar;
    private final InteractionListener listener;
    private final SenderAccess<JdaSender> senders;

    private JdaPlatform(Builder builder, CommandStore store) {
        this.logger = adapt(builder.logger);
        this.permissions = builder.permissions;
        this.executor = builder.executor != null ? builder.executor : Executors.newVirtualThreadPerTaskExecutor();
        boolean discordPermissions = permissions instanceof DiscordPermissions;
        this.registrar = new SlashRegistrar(types -> new SlashSchema(types, discordPermissions, logger));
        Executor delay = builder.syncDelay.isZero()
                ? Runnable::run
                : CompletableFuture.delayedExecutor(builder.syncDelay.toMillis(), TimeUnit.MILLISECONDS);
        registrar.sync(new CommandSync(store, registrar::commands, delay, logger));
        this.listener = new InteractionListener(registrar, logger);
        this.senders = new Senders(permissions);
    }

    /**
     * Starts the platform of a bot.
     *
     * @param jda the bot
     * @return the builder of the platform
     */
    public static Builder builder(JDA jda) {
        return new Builder(jda);
    }

    @Override
    public String name() {
        return "jda";
    }

    @Override
    public Class<JdaSender> senderType() {
        return JdaSender.class;
    }

    @Override
    public SenderAccess<JdaSender> senders() {
        return senders;
    }

    /** Answers the interaction with an ephemeral message. */
    @Override
    public MessageSink<JdaSender> messages() {
        return (sender, message) -> Replies.send(sender.interaction(),
                MessageCreateData.fromContent(message.plainText()), true);
    }

    @Override
    public CommandRegistrar<JdaSender> registrar() {
        return registrar;
    }

    /** Defers the answer of the interaction, then runs the command on the pool of the platform. */
    @Override
    public ExecutionScheduler scheduler() {
        return task -> {
            Deferral.deferCurrent();
            executor.execute(task);
        };
    }

    @Override
    public PlatformLogger logger() {
        return logger;
    }

    /**
     * Registers the types of {@link User}, {@link Member}, {@link Role}, {@link GuildChannel}, {@link TextChannel},
     * {@link VoiceChannel} and {@link Message.Attachment}.
     */
    @Override
    public void contribute(ArgumentTypeRegistry<JdaSender> types) {
        registrar.bind(types);
        types.register(User.class, NativeType.user());
        types.register(Member.class, NativeType.member());
        types.register(Role.class, NativeType.role());
        types.register(GuildChannel.class, NativeType.channel(GuildChannel.class, Set.of()));
        types.register(TextChannel.class, NativeType.channel(TextChannel.class, Set.of(ChannelType.TEXT)));
        types.register(VoiceChannel.class, NativeType.channel(VoiceChannel.class, Set.of(ChannelType.VOICE)));
        types.register(Message.Attachment.class, NativeType.attachment());
    }

    /** The English texts of the {@link JdaMessageKeys}. */
    @Override
    public MessageSource texts() {
        return TEXTS;
    }

    /** The listener of the interactions, which the builder adds to the bot. */
    InteractionListener listener() {
        return listener;
    }

    private static PlatformLogger adapt(Logger logger) {
        return new PlatformLogger() {
            @Override
            public void warn(String message) {
                logger.warn(message);
            }

            @Override
            public void error(String message, Throwable cause) {
                logger.error(message, cause);
            }
        };
    }

    /** What the library asks about a sender. */
    private record Senders(JdaPermissions permissions) implements SenderAccess<JdaSender> {

        @Override
        public boolean hasPermission(JdaSender sender, String permission) {
            return permissions.has(sender, permission);
        }

        /** The language of the Discord client of the user. */
        @Override
        public Locale locale(JdaSender sender) {
            return sender.interaction().getUserLocale().toLocale();
        }

        @Override
        public String typeName(Class<?> type) {
            if (GuildSender.class.isAssignableFrom(type)) {
                return "server member";
            }
            if (PrivateSender.class.isAssignableFrom(type)) {
                return "user in direct messages";
            }
            return SenderAccess.super.typeName(type);
        }
    }

    /** Configures a {@link JdaPlatform}. */
    public static final class Builder {

        private final JDA jda;
        private Long guildId;
        private JdaPermissions permissions = JdaPermissions.discord();
        private Logger logger = LoggerFactory.getLogger("CommandsAPI");
        private Executor executor;
        private Duration syncDelay = Duration.ofSeconds(1);
        private CommandStore store;

        private Builder(JDA jda) {
            this.jda = Objects.requireNonNull(jda, "jda");
        }

        /**
         * Registers the commands in one guild instead of globally. Discord shows the commands of a guild at once,
         * which suits a bot under development; the bot must be in the guild, and JDA ready.
         *
         * @param guildId the identifier of the guild
         * @return this builder
         */
        public Builder guild(long guildId) {
            this.guildId = guildId;
            return this;
        }

        /**
         * Sets what the permissions of the commands mean; by default, {@link JdaPermissions#discord()}.
         *
         * @param permissions the permissions
         * @return this builder
         */
        public Builder permissions(JdaPermissions permissions) {
            this.permissions = Objects.requireNonNull(permissions, "permissions");
            return this;
        }

        /**
         * Sets the logger of the library; by default, the SLF4J logger {@code CommandsAPI}.
         *
         * @param logger the logger
         * @return this builder
         */
        public Builder logger(Logger logger) {
            this.logger = Objects.requireNonNull(logger, "logger");
            return this;
        }

        /**
         * Sets where the asynchronous commands run; by default, a virtual thread each.
         *
         * @param executor the executor
         * @return this builder
         */
        public Builder executor(Executor executor) {
            this.executor = Objects.requireNonNull(executor, "executor");
            return this;
        }

        /**
         * Sets how long the platform waits after a registration before it sends the commands to Discord, to send
         * the next registrations in the same request; one second by default. With zero, every change is sent at
         * once.
         *
         * @param delay the delay
         * @return this builder
         */
        public Builder syncDelay(Duration delay) {
            Objects.requireNonNull(delay, "delay");
            if (delay.isNegative()) {
                throw new IllegalArgumentException("The delay is negative: " + delay);
            }
            this.syncDelay = delay;
            return this;
        }

        /** Replaces Discord, for the tests. */
        Builder store(CommandStore store) {
            this.store = store;
            return this;
        }

        /**
         * Creates the platform, and adds its listener of interactions to the bot.
         *
         * @return the platform
         */
        public JdaPlatform build() {
            JdaPlatform platform = new JdaPlatform(this, store != null ? store : new JdaCommandStore(jda, guildId));
            jda.addEventListener(platform.listener);
            return platform;
        }
    }
}
