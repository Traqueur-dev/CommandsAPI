package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.bukkit.BukkitMessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

/** An online player, by exact name; the suggestions leave out the players the sender cannot see. */
public final class PlayerType implements ArgumentType<CommandSender, Player> {

    private final Supplier<Server> server;

    /**
     * Creates the type.
     *
     * @param server the server the players are on
     */
    public PlayerType(Supplier<Server> server) {
        this.server = server;
    }

    @Override
    public Class<Player> valueType() {
        return Player.class;
    }

    @Override
    public ParseResult<Player> parse(CommandSender sender, String input) {
        Player player = server.get().getPlayerExact(input);
        if (player == null || !canSee(sender, player)) {
            return ParseResult.failure(BukkitMessageKeys.PLAYER_NOT_FOUND, input);
        }
        return ParseResult.success(player);
    }

    @Override
    public List<Suggestion> suggest(CommandSender sender, String input) {
        return server.get().getOnlinePlayers().stream()
                .filter(player -> canSee(sender, player))
                .map(player -> Suggestion.of(player.getName()))
                .toList();
    }

    private static boolean canSee(CommandSender sender, Player player) {
        return !(sender instanceof Player viewer) || viewer.canSee(player);
    }
}
