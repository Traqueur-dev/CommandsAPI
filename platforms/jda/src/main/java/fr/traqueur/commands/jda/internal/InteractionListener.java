package fr.traqueur.commands.jda.internal;

import fr.traqueur.commands.command.CommandNode;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.jda.Discord;
import fr.traqueur.commands.jda.JdaSender;
import fr.traqueur.commands.spi.CommandInput;
import fr.traqueur.commands.spi.PlatformLogger;
import fr.traqueur.commands.suggestion.Suggestion;
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.AutoCompleteQuery;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.CommandAutoCompleteInteraction;
import net.dv8tion.jda.api.interactions.commands.CommandInteractionPayload;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.SlashCommandInteraction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Runs the slash commands Discord sends, and completes their options.
 *
 * <p>An option becomes a named value: the users, members, roles, channels and attachments Discord resolved are
 * given as they are, the other options as their text, which the argument type of the parameter reads. A slash
 * command this manager does not have is left to the other listeners of the bot.</p>
 */
public final class InteractionListener extends ListenerAdapter {

    private static final int MAX_CHOICES = 25;
    private static final int MAX_CHOICE_LENGTH = 100;

    private final SlashRegistrar registrar;
    private final PlatformLogger logger;

    /**
     * Creates the listener.
     *
     * @param registrar the registered commands
     * @param logger    where to report an interaction that could not be answered
     */
    public InteractionListener(SlashRegistrar registrar, PlatformLogger logger) {
        this.registrar = registrar;
        this.logger = logger;
    }

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        run(event.getInteraction());
    }

    @Override
    public void onCommandAutoCompleteInteraction(CommandAutoCompleteInteractionEvent event) {
        complete(event.getInteraction());
    }

    /**
     * Runs a slash command.
     *
     * @param interaction the interaction of the command
     */
    public void run(SlashCommandInteraction interaction) {
        Optional<SlashRegistrar.Entry> entry = registrar.entry(interaction.getName());
        if (entry.isEmpty()) {
            return;
        }
        List<String> path = path(interaction);
        Optional<List<CommandNode<JdaSender>>> chain = SlashRegistrar.chain(entry.get().root(), path);
        boolean ephemeral = chain.map(InteractionListener::ephemeral).orElse(false);
        JdaSender sender = JdaSender.of(interaction, ephemeral);
        Map<String, Object> arguments = arguments(interaction.getOptions(), chain.map(List::getLast));
        Deferral.during(() -> {
            if (!interaction.isAcknowledged()) {
                interaction.deferReply(ephemeral).queue();
            }
        }, () -> entry.get().dispatcher().dispatch(sender, CommandInput.named(path, arguments)));
    }

    /**
     * Completes the option being typed.
     *
     * @param interaction the interaction of the completion
     */
    public void complete(CommandAutoCompleteInteraction interaction) {
        Optional<SlashRegistrar.Entry> entry = registrar.entry(interaction.getName());
        if (entry.isEmpty()) {
            return;
        }
        List<String> path = path(interaction);
        AutoCompleteQuery focused = interaction.getFocusedOption();
        Optional<Parameter<?>> parameter = SlashRegistrar.chain(entry.get().root(), path)
                .flatMap(chain -> parameter(chain.getLast(), focused.getName()));
        List<Command.Choice> choices = new ArrayList<>();
        if (parameter.isPresent()) {
            List<Suggestion> suggestions = entry.get().dispatcher().suggest(JdaSender.of(interaction, false), path,
                    parameter.get().name(), focused.getValue());
            for (Suggestion suggestion : suggestions) {
                choice(suggestion.text(), focused.getType()).ifPresent(choices::add);
                if (choices.size() == MAX_CHOICES) {
                    break;
                }
            }
        }
        interaction.replyChoices(choices).queue(null, failure -> logger.warn(
                "Could not complete the option '" + focused.getName() + "' of /" + String.join(" ", path) + ": "
                        + failure.getMessage()));
    }

    private static List<String> path(CommandInteractionPayload interaction) {
        List<String> path = new ArrayList<>(3);
        path.add(interaction.getName());
        if (interaction.getSubcommandGroup() != null) {
            path.add(interaction.getSubcommandGroup());
        }
        if (interaction.getSubcommandName() != null) {
            path.add(interaction.getSubcommandName());
        }
        return path;
    }

    private static boolean ephemeral(List<CommandNode<JdaSender>> chain) {
        for (int i = chain.size() - 1; i >= 0; i--) {
            Optional<Boolean> value = chain.get(i).metadata().get(Discord.EPHEMERAL);
            if (value.isPresent()) {
                return value.get();
            }
        }
        return false;
    }

    private static Optional<Parameter<?>> parameter(CommandNode<JdaSender> node, String option) {
        return node.parameters().stream().filter(parameter -> parameter.name().equalsIgnoreCase(option)).findFirst();
    }

    private static Map<String, Object> arguments(List<OptionMapping> options, Optional<CommandNode<JdaSender>> node) {
        Map<String, Object> arguments = new HashMap<>();
        for (OptionMapping option : options) {
            Optional<Parameter<?>> parameter = node.flatMap(found -> parameter(found, option.getName()));
            String name = parameter.map(Parameter::name).orElse(option.getName());
            arguments.put(name, value(option, parameter));
        }
        return arguments;
    }

    /** The value Discord resolved, if the parameter takes it; the text of the option otherwise. */
    private static Object value(OptionMapping option, Optional<Parameter<?>> parameter) {
        Object resolved = switch (option.getType()) {
            case USER -> parameter.filter(found -> found.type() == net.dv8tion.jda.api.entities.Member.class).isPresent()
                    ? option.getAsMember()
                    : option.getAsUser();
            case ROLE -> option.getAsRole();
            case CHANNEL -> option.getAsChannel();
            case ATTACHMENT -> option.getAsAttachment();
            case MENTIONABLE -> option.getAsMentionable();
            default -> null;
        };
        if (resolved != null && parameter.filter(found -> found.type().isInstance(resolved)).isPresent()) {
            return resolved;
        }
        return option.getAsString();
    }

    private static Optional<Command.Choice> choice(String text, OptionType type) {
        if (text.isEmpty() || text.length() > MAX_CHOICE_LENGTH) {
            return Optional.empty();
        }
        try {
            return Optional.of(switch (type) {
                case INTEGER -> new Command.Choice(text, Long.parseLong(text));
                case NUMBER -> new Command.Choice(text, Double.parseDouble(text));
                default -> new Command.Choice(text, text);
            });
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
