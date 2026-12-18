package fr.traqueur.commands.jda.internal;

import fr.traqueur.commands.argument.ArgumentShape;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ArgumentTypeRegistry;
import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.InvalidCommandException;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.jda.Discord;
import fr.traqueur.commands.jda.GuildSender;
import fr.traqueur.commands.jda.JdaSender;
import fr.traqueur.commands.spi.PlatformLogger;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.interactions.InteractionContextType;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandGroupData;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Turns a command tree into slash commands, and refuses the trees Discord would.
 *
 * <p>A root command is a slash command; a child without children, a subcommand; a child with children, a group
 * of subcommands. Each label, the name or an alias, is one entry, since Discord has no aliases. A parameter
 * becomes an option of the type of its {@link ArgumentShape}: Discord checks the numbers and offers the choices,
 * users, roles and channels itself.</p>
 */
public final class SlashSchema {

    /** The most slash commands a bot has, globally or in one guild. */
    public static final int MAX_COMMANDS = 100;

    private static final int MAX_CHILDREN = 25;
    private static final int MAX_OPTIONS = 25;
    private static final int MAX_CHOICES = 25;
    private static final int MAX_DESCRIPTION = 100;
    private static final int MAX_CHOICE_LENGTH = 100;
    private static final long MAX_INTEGER = 1L << 53;
    private static final Pattern NAME = Pattern.compile("^[-_'\\p{L}\\p{N}\\p{sc=Deva}\\p{sc=Thai}]{1,32}$");

    private final ArgumentTypeRegistry<JdaSender> types;
    private final boolean discordPermissions;
    private final PlatformLogger logger;

    /**
     * Creates the schema.
     *
     * @param types              the argument types of the manager
     * @param discordPermissions whether the permissions are the Discord ones, which Discord then checks too
     * @param logger             where to report the parts of a command Discord cannot run
     */
    public SlashSchema(ArgumentTypeRegistry<JdaSender> types, boolean discordPermissions, PlatformLogger logger) {
        this.types = types;
        this.discordPermissions = discordPermissions;
        this.logger = logger;
    }

    /**
     * Builds the slash commands of a root command, one per label.
     *
     * @param root the root command
     * @return the slash commands
     * @throws InvalidCommandException if Discord would refuse the command
     */
    public List<SlashCommandData> build(CommandNode<JdaSender> root) {
        checkPermissions(root.name(), root);
        try {
            return slashCommands(root);
        } catch (InvalidCommandException e) {
            throw e;
        } catch (IllegalArgumentException e) {
            // a limit JDA checks and this class does not
            throw new InvalidCommandException(root.name(), e.getMessage());
        }
    }

    private List<SlashCommandData> slashCommands(CommandNode<JdaSender> root) {
        List<SlashCommandData> commands = new ArrayList<>();
        for (String label : root.labels()) {
            String path = label;
            SlashCommandData data = Commands.slash(name(path, label), description(path, root));
            if (root.children().isEmpty()) {
                options(path, root).forEach(data::addOptions);
            } else {
                unreachable(path, root);
                checkCount(path, "subcommands and groups", root.children().stream().mapToInt(c -> c.labels().size()).sum(),
                        MAX_CHILDREN);
                for (CommandNode<JdaSender> child : root.children()) {
                    for (String childLabel : child.labels()) {
                        String childPath = path + " " + childLabel;
                        if (child.children().isEmpty()) {
                            data.addSubcommands(subcommand(childPath, childLabel, child));
                        } else {
                            data.addSubcommandGroups(group(childPath, childLabel, child));
                        }
                    }
                }
            }
            root.permission().flatMap(this::discordPermission)
                    .ifPresent(permission -> data.setDefaultPermissions(DefaultMemberPermissions.enabledFor(permission)));
            if (root.senderType().filter(GuildSender.class::equals).isPresent()) {
                data.setContexts(InteractionContextType.GUILD);
            }
            data.setNSFW(root.metadata().getOrDefault(Discord.NSFW, false));
            commands.add(data);
        }
        return List.copyOf(commands);
    }

    private SubcommandGroupData group(String path, String label, CommandNode<JdaSender> node) {
        unreachable(path, node);
        checkCount(path, "subcommands", node.children().stream().mapToInt(c -> c.labels().size()).sum(), MAX_CHILDREN);
        SubcommandGroupData group = new SubcommandGroupData(name(path, label), description(path, node));
        for (CommandNode<JdaSender> child : node.children()) {
            for (String childLabel : child.labels()) {
                String childPath = path + " " + childLabel;
                if (!child.children().isEmpty()) {
                    throw new InvalidCommandException(childPath, "Discord nests subcommands two levels deep at most, "
                            + "and this one has subcommands of its own");
                }
                group.addSubcommands(subcommand(childPath, childLabel, child));
            }
        }
        return group;
    }

    private SubcommandData subcommand(String path, String label, CommandNode<JdaSender> node) {
        SubcommandData data = new SubcommandData(name(path, label), description(path, node));
        options(path, node).forEach(data::addOptions);
        return data;
    }

    private void unreachable(String path, CommandNode<JdaSender> node) {
        if (node.isExecutable() || !node.parameters().isEmpty()) {
            logger.warn("Command '" + path + "': Discord runs only the subcommands of a command that has some; "
                    + "its own executor and arguments cannot be reached. Move them to a subcommand.");
        }
    }

    private List<OptionData> options(String path, CommandNode<JdaSender> node) {
        checkCount(path, "options", node.parameters().size(), MAX_OPTIONS);
        List<OptionData> options = new ArrayList<>();
        for (Parameter<?> parameter : node.parameters()) {
            options.add(option(path, node, parameter));
        }
        return options;
    }

    private OptionData option(String path, CommandNode<JdaSender> node, Parameter<?> parameter) {
        ArgumentType<JdaSender, ?> type = typeOf(path, parameter);
        String name = name(path + " <" + parameter.name() + ">", parameter.name());
        String description = parameter.description().isBlank() ? parameter.name() : parameter.description();
        checkDescription(path + " <" + parameter.name() + ">", description);
        boolean suggested = node.suggestions(parameter.name()).isPresent();
        boolean required = !parameter.isOptional();

        if (type instanceof NativeType<?> nativeType) {
            OptionData option = new OptionData(nativeType.option(), name, description, required);
            if (!nativeType.channelTypes().isEmpty()) {
                option.setChannelTypes(nativeType.channelTypes());
            }
            return option;
        }
        if (parameter.isGreedy()) {
            return new OptionData(OptionType.STRING, name, description, required, suggested || suggests(type));
        }
        return switch (type.shape()) {
            case ArgumentShape.Bool bool -> new OptionData(OptionType.BOOLEAN, name, description, required);
            case ArgumentShape.IntegerRange range -> new OptionData(OptionType.INTEGER, name, description, required, suggested)
                    .setRequiredRange(Math.max(range.min(), -MAX_INTEGER), Math.min(range.max(), MAX_INTEGER));
            case ArgumentShape.DecimalRange range -> new OptionData(OptionType.NUMBER, name, description, required, suggested)
                    .setRequiredRange(Math.max(range.min(), (double) -MAX_INTEGER), Math.min(range.max(), (double) MAX_INTEGER));
            case ArgumentShape.Choice choice when !suggested && choice.values().size() <= MAX_CHOICES -> {
                OptionData option = new OptionData(OptionType.STRING, name, description, required);
                for (String value : choice.values()) {
                    if (value.isEmpty() || value.length() > MAX_CHOICE_LENGTH) {
                        throw new InvalidCommandException(path, "the choice '" + value + "' of '" + parameter.name()
                                + "' is not 1 to " + MAX_CHOICE_LENGTH + " characters long");
                    }
                    option.addChoice(value, value);
                }
                yield option;
            }
            case ArgumentShape.Choice choice -> new OptionData(OptionType.STRING, name, description, required, true);
            case ArgumentShape.Custom custom -> new OptionData(OptionType.STRING, name, description, required, true);
            case ArgumentShape.Word word -> new OptionData(OptionType.STRING, name, description, required, suggested || suggests(type));
            case ArgumentShape.Greedy greedy -> new OptionData(OptionType.STRING, name, description, required, suggested || suggests(type));
        };
    }

    @SuppressWarnings("unchecked")
    private ArgumentType<JdaSender, ?> typeOf(String path, Parameter<?> parameter) {
        Optional<? extends ArgumentType<?, ?>> explicit = parameter.argumentType();
        if (explicit.isPresent()) {
            return (ArgumentType<JdaSender, ?>) explicit.get();
        }
        return types.find(parameter.type()).map(type -> (ArgumentType<JdaSender, ?>) type)
                .orElseThrow(() -> new InvalidCommandException(path, "no argument type for '" + parameter.name() + "'"));
    }

    /** Whether a type gives suggestions of its own: its values are then completed as they are typed. */
    private static boolean suggests(ArgumentType<?, ?> type) {
        try {
            return type.getClass().getMethod("suggest", Object.class, String.class).getDeclaringClass() != ArgumentType.class;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    private void checkPermissions(String path, CommandNode<JdaSender> node) {
        if (discordPermissions) {
            node.permission().filter(permission -> discordPermission(permission).isEmpty()).ifPresent(permission -> {
                throw new InvalidCommandException(path, "'" + permission + "' is not a Discord permission, such as "
                        + "BAN_MEMBERS; give the platform your own JdaPermissions to use other permissions");
            });
        }
        for (CommandNode<JdaSender> child : node.children()) {
            checkPermissions(path + " " + child.name(), child);
        }
    }

    private Optional<Permission> discordPermission(String permission) {
        return discordPermissions ? DiscordPermissions.parse(permission) : Optional.empty();
    }

    private static String name(String path, String label) {
        String name = label.toLowerCase(Locale.ROOT);
        if (!NAME.matcher(name).matches()) {
            throw new InvalidCommandException(path, "'" + label + "' is not a Discord name: 1 to 32 letters, "
                    + "digits, '-', '_' or apostrophes");
        }
        return name;
    }

    private static String description(String path, CommandNode<JdaSender> node) {
        String description = node.description().isBlank() ? "/" + path : node.description();
        checkDescription(path, description);
        return description;
    }

    private static void checkDescription(String path, String description) {
        if (description.length() > MAX_DESCRIPTION) {
            throw new InvalidCommandException(path, "Discord takes descriptions of " + MAX_DESCRIPTION
                    + " characters at most, this one has " + description.length());
        }
    }

    private static void checkCount(String path, String what, int count, int max) {
        if (count > max) {
            throw new InvalidCommandException(path, "Discord takes " + max + " " + what + " at most, this command has "
                    + count + " (each alias counts)");
        }
    }
}
