package fr.traqueur.commands.bukkit.internal.paper;

import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.bukkit.internal.PlayerType;
import fr.traqueur.commands.bukkit.internal.WorldType;
import fr.traqueur.commands.brigadier.NativeArgument;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.function.Function;

/**
 * The vanilla argument types for the Bukkit types of the platform: the client completes and checks them.
 * <p>
 * A player is a vanilla single-player selector: a name or a selector such as {@code @p}. As with the Bukkit type,
 * a player hidden from the sender is not found.
 * </p>
 */
final class PaperNativeTypes implements Function<ArgumentType<CommandSender, ?>, Optional<NativeArgument<CommandSourceStack>>> {

    private static final SimpleCommandExceptionType PLAYER_NOT_FOUND =
            new SimpleCommandExceptionType(new LiteralMessage("No player was found"));

    @Override
    public Optional<NativeArgument<CommandSourceStack>> apply(ArgumentType<CommandSender, ?> type) {
        if (type instanceof PlayerType) {
            return Optional.of(new NativeArgument<>(ArgumentTypes.player(), PaperNativeTypes::player));
        }
        if (type instanceof WorldType) {
            return Optional.of(new NativeArgument<>(ArgumentTypes.world(),
                    (context, name) -> context.getArgument(name, World.class)));
        }
        return Optional.empty();
    }

    private static Player player(com.mojang.brigadier.context.CommandContext<CommandSourceStack> context, String name)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Player player = context.getArgument(name, PlayerSelectorArgumentResolver.class).resolve(source).getFirst();
        if (source.getSender() instanceof Player viewer && !viewer.canSee(player)) {
            throw PLAYER_NOT_FOUND.create();
        }
        return player;
    }
}
