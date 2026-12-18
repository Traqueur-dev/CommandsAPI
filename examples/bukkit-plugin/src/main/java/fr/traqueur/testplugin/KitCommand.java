package fr.traqueur.testplugin;

import fr.traqueur.commands.command.CommandContext;
import fr.traqueur.commands.command.CommandDefinition;
import fr.traqueur.commands.command.Parameter;
import fr.traqueur.commands.suggestion.SuggestionProvider;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /kit}: lists the kits; {@code /kit give <kit> [amount]} gives one. */
final class KitCommand extends CommandDefinition<CommandSender> {

    KitCommand() {
        super("kit");
        aliases("kits");
        description("Lists the kits");
        subcommand(new Give());
    }

    @Override
    protected void execute(CommandContext<CommandSender> context) {
        context.sender().sendMessage("Kits: starter, pro");
    }

    /** {@code /kit give <kit> [amount]}, for players. */
    private static final class Give extends CommandDefinition<CommandSender> {

        private final Parameter<String> kit = required("kit", String.class);
        private final Parameter<Integer> amount = optional("amount", Integer.class, 1);

        Give() {
            super("give");
            permission("example.kit.give");
            senderType(Player.class);
            suggests(kit, SuggestionProvider.of("starter", "pro"));
        }

        @Override
        protected void execute(CommandContext<CommandSender> context) {
            context.sender().sendMessage("Giving " + context.get(amount) + " " + context.get(kit) + " kit(s)");
        }
    }
}
