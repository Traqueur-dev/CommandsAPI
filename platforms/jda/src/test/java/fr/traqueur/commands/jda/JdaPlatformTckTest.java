package fr.traqueur.commands.jda;

import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.jda.internal.SlashRegistrar;
import fr.traqueur.commands.spi.Platform;
import fr.traqueur.commands.tck.PlatformTck;
import fr.traqueur.commands.tck.TckHarness;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandGroupData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The platform suite, on slash commands. A command line becomes the interaction the Discord client would send
 * from the commands the platform gave Discord: its first words name the command, its group and its subcommand,
 * the next ones fill the options in order. Unlike the client, the harness also sends what the client would refuse,
 * such as a word in a number option or one option too many, as a client with an outdated list of commands can:
 * the platform must answer them like the other platforms.
 */
class JdaPlatformTckTest extends PlatformTck<JdaSender> {

    @Override
    protected TckHarness<JdaSender> createHarness() {
        return new Harness();
    }

    private static final class Harness implements TckHarness<JdaSender> {

        private final FakeDiscord discord = new FakeDiscord();
        private final Map<Long, Set<String>> permissions = new HashMap<>();
        private final User console = discord.user("console");
        private final JdaPlatform platform = discord.platform()
                .permissions((sender, permission) -> sender.user().getIdLong() == console.getIdLong()
                        || permissions.getOrDefault(sender.user().getIdLong(), Set.of()).contains(permission))
                .build();

        @Override
        public Platform<JdaSender> platform() {
            return platform;
        }

        @Override
        public JdaSender player(String name, String... granted) {
            User user = discord.user(name);
            permissions.put(user.getIdLong(), Set.of(granted));
            Member member = discord.member(user);
            return new GuildSender(discord.slash(user, member, List.of("none"), List.of()), false);
        }

        @Override
        public JdaSender console() {
            return new PrivateSender(discord.slash(console, null, List.of("none"), List.of()), false);
        }

        @Override
        public Class<? extends JdaSender> playerType() {
            return GuildSender.class;
        }

        @Override
        public List<String> messages(JdaSender sender) {
            return discord.texts(sender.user());
        }

        @Override
        public void execute(JdaSender sender, String commandLine) {
            Optional<Invocation> invocation = invocation(Arrays.asList(commandLine.split(" ")));
            invocation.ifPresent(found -> platform.listener().run(discord.slash(sender.user(), member(sender),
                    found.path(), options(found))));
        }

        @Override
        public List<String> suggest(JdaSender sender, String commandLine) {
            List<String> words = Arrays.asList(commandLine.split(" ", -1));
            Optional<Invocation> invocation = invocation(words.subList(0, words.size() - 1));
            if (invocation.isEmpty() || invocation.get().words().size() >= invocation.get().schema().size()) {
                return List.of();
            }
            Invocation found = invocation.get();
            OptionData option = found.schema().get(found.words().size());
            OptionMapping focused = discord.option(option.getName(), option.getType(), words.getLast());
            List<String> choices = new ArrayList<>();
            platform.listener().complete(discord.completion(sender.user(), member(sender), found.path(),
                    options(found), focused, choices));
            return choices;
        }

        /**
         * Fills the options with the words, in order. A greedy parameter takes the rest of the line; a word past
         * the options is sent as an option the command does not have.
         */
        private List<OptionMapping> options(Invocation invocation) {
            List<OptionMapping> options = new ArrayList<>();
            List<String> words = invocation.words();
            for (int i = 0; i < words.size(); i++) {
                if (i >= invocation.schema().size()) {
                    options.add(discord.option("extra" + i, OptionType.STRING, words.get(i)));
                    continue;
                }
                OptionData option = invocation.schema().get(i);
                boolean greedy = i < invocation.parameters().size() && invocation.parameters().get(i).isGreedy();
                String value = greedy ? String.join(" ", words.subList(i, words.size())) : words.get(i);
                options.add(discord.option(option.getName(), option.getType(), value));
                if (greedy) {
                    break;
                }
            }
            return options;
        }

        private Member member(JdaSender sender) {
            return sender instanceof GuildSender guild ? guild.member() : null;
        }

        /** Reads a command line as the Discord client fills a slash command. */
        private Optional<Invocation> invocation(List<String> line) {
            SlashCommandData command = discord.commands.get(line.getFirst().toLowerCase(Locale.ROOT));
            if (command == null) {
                return Optional.empty();
            }
            List<String> path = new ArrayList<>(List.of(command.getName()));
            List<String> words = line.subList(1, line.size());
            List<OptionData> schema = command.getOptions();
            String first = words.isEmpty() ? "" : words.getFirst();
            Optional<SubcommandGroupData> group = command.getSubcommandGroups().stream()
                    .filter(candidate -> candidate.getName().equalsIgnoreCase(first)).findFirst();
            List<SubcommandData> subcommands = command.getSubcommands();
            if (group.isPresent()) {
                path.add(group.get().getName());
                words = words.subList(1, words.size());
                subcommands = group.get().getSubcommands();
            }
            List<String> rest = words;
            Optional<SubcommandData> subcommand = rest.isEmpty() ? Optional.empty() : subcommands.stream()
                    .filter(candidate -> candidate.getName().equalsIgnoreCase(rest.getFirst())).findFirst();
            if (subcommand.isPresent()) {
                path.add(subcommand.get().getName());
                words = words.subList(1, words.size());
                schema = subcommand.get().getOptions();
            }
            return Optional.of(new Invocation(path, words, schema, parameters(path)));
        }

        /** The parameters of the command, to give a greedy one the rest of the line. */
        private List<Parameter<?>> parameters(List<String> path) {
            SlashRegistrar registrar = (SlashRegistrar) platform.registrar();
            return registrar.entry(path.getFirst())
                    .flatMap(entry -> SlashRegistrar.chain(entry.root(), path))
                    .map(chain -> chain.getLast().parameters())
                    .orElse(List.of());
        }

        @Override
        public boolean isRegistered(String label) {
            return discord.commands.containsKey(label);
        }

        @Override
        public void registerForeignCommand(String label) {
            throw new UnsupportedOperationException("The manager owns every slash command of its scope");
        }

        @Override
        public boolean runsForeignCommand(String label) {
            return false;
        }

        @Override
        public boolean hasForeignCommands() {
            return false;
        }

        @Override
        public boolean completesSubcommands() {
            return false;
        }

        /** A slash command filled from words: its path, the words left for its options, and its options. */
        private record Invocation(List<String> path, List<String> words, List<OptionData> schema,
                                  List<Parameter<?>> parameters) {
        }
    }
}
