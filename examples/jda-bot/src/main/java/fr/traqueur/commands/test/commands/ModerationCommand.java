package fr.traqueur.commands.test.commands;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.jda.Discord;
import fr.traqueur.commands.jda.GuildSender;
import fr.traqueur.commands.jda.JdaSender;
import net.dv8tion.jda.api.entities.Member;

import java.util.concurrent.TimeUnit;

/**
 * Moderation tools. The permission is a Discord one: Discord hides the command from the members without it, and
 * the library checks it again. The replies are ephemeral.
 */
public final class ModerationCommand extends CommandDefinition<JdaSender> {

    public ModerationCommand() {
        super("moderation");
        description("Moderation tools");
        permission("MODERATE_MEMBERS");
        senderType(GuildSender.class);
        metadata(Discord.EPHEMERAL, true);
        subcommand(new Timeout());
    }

    private static final class Timeout extends CommandDefinition<JdaSender> {

        private final Parameter<Member> member = parameter(Parameter.required("member", Member.class)
                .withDescription("The member to time out"));
        private final Parameter<String> reason = greedy("reason");

        Timeout() {
            super("timeout");
            description("Times a member out for ten minutes");
            // the request to Discord can take a while: the answer is deferred
            async();
        }

        @Override
        protected void execute(CommandContext<JdaSender> context) {
            Member target = context.get(member);
            target.timeoutFor(10, TimeUnit.MINUTES).reason(context.get(reason)).complete();
            context.sender().reply(target.getEffectiveName() + " is timed out for ten minutes.");
        }
    }
}
