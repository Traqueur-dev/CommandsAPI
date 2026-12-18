package fr.traqueur.commands.test.commands;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.jda.GuildSender;
import fr.traqueur.commands.jda.JdaSender;
import net.dv8tion.jda.api.entities.Member;

import java.time.format.DateTimeFormatter;

/** Shows a member of the server; for servers only, so Discord hides it in direct messages. */
public final class UserInfoCommand extends CommandDefinition<JdaSender> {

    private final Parameter<Member> target = parameter(Parameter.optional("member", Member.class)
            .withDescription("The member to show; you by default"));

    public UserInfoCommand() {
        super("userinfo");
        description("Shows a member of the server");
        senderType(GuildSender.class);
    }

    @Override
    protected void execute(CommandContext<JdaSender> context) {
        GuildSender sender = (GuildSender) context.sender();
        Member member = context.find(target).orElse(sender.member());
        sender.reply(member.getEffectiveName() + " joined on "
                + member.getTimeJoined().format(DateTimeFormatter.ISO_LOCAL_DATE)
                + " and has " + member.getRoles().size() + " roles.");
    }
}
