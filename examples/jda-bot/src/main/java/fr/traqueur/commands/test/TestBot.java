package fr.traqueur.commands.test;

import fr.traqueur.commands.CommandManager;
import fr.traqueur.commands.annotations.Annotations;
import fr.traqueur.commands.argument.ArgumentTypes;
import fr.traqueur.commands.command.Command;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.jda.Discord;
import fr.traqueur.commands.jda.JdaCommands;
import fr.traqueur.commands.jda.JdaSender;
import fr.traqueur.commands.test.commands.ModerationCommand;
import fr.traqueur.commands.test.commands.TagCommand;
import fr.traqueur.commands.test.commands.UserInfoCommand;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.User;

/**
 * A bot that shows the Discord platform.
 *
 * <p>{@code DISCORD_BOT_TOKEN} is the token of the bot. With {@code DISCORD_GUILD_ID}, the commands are those of
 * one guild, which Discord shows at once; without it, they are global.</p>
 */
public final class TestBot {

    private TestBot() {
    }

    public static void main(String[] args) throws InterruptedException {
        String token = System.getenv("DISCORD_BOT_TOKEN");
        if (token == null || token.isBlank()) {
            System.err.println("Set DISCORD_BOT_TOKEN to the token of the bot.");
            return;
        }
        JDA jda = JDABuilder.createLight(token).build().awaitReady();
        String guild = System.getenv("DISCORD_GUILD_ID");
        CommandManager<JdaSender> commands = guild == null || guild.isBlank()
                ? JdaCommands.create(jda)
                : JdaCommands.create(jda, Long.parseUnsignedLong(guild));

        // Builder
        commands.register(Command.<JdaSender>named("ping")
                .description("Measures the latency of the bot")
                .executes(context -> context.sender().reply("Pong: " + jda.getGatewayPing() + " ms"))
                .build());

        commands.register(Command.<JdaSender>named("greet")
                .description("Greets a user, for your eyes only")
                .metadata(Discord.EPHEMERAL, true)
                .argument(Parameter.required("user", User.class).withDescription("Who to greet"))
                .argument(Parameter.optional("times", ArgumentTypes.<JdaSender>integer(1, 5), 1)
                        .withDescription("How many times"))
                .executes(context -> {
                    User user = context.get("user");
                    int times = context.get("times");
                    context.sender().reply(("Hello " + user.getAsMention() + "! ").repeat(times).strip());
                })
                .build());

        commands.register(Command.<JdaSender>named("math")
                .description("Small calculations")
                .subcommand(Command.<JdaSender>named("add")
                        .description("Adds two numbers")
                        .argument("a", double.class)
                        .argument("b", double.class)
                        .executes(context -> {
                            double a = context.get("a");
                            double b = context.get("b");
                            context.sender().reply(a + " + " + b + " = " + (a + b));
                        }))
                .subcommand(Command.<JdaSender>named("divide")
                        .description("Divides a number by another")
                        .argument("a", double.class)
                        .argument("b", ArgumentTypes.<JdaSender>decimal(0.001, 1_000_000))
                        .executes(context -> {
                            double a = context.get("a");
                            double b = context.get("b");
                            context.sender().reply(a + " / " + b + " = " + (a / b));
                        }))
                .build());

        // Classes
        commands.register(new UserInfoCommand());
        commands.register(new ModerationCommand());

        // Annotations
        Annotations.of(commands).register(new TagCommand());
    }
}
