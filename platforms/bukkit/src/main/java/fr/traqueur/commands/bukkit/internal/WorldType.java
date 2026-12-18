package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.argument.ArgumentType;
import fr.traqueur.commands.argument.ParseResult;
import fr.traqueur.commands.bukkit.BukkitMessageKeys;
import fr.traqueur.commands.suggestion.Suggestion;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.function.Supplier;

/** A loaded world, by name. */
public final class WorldType implements ArgumentType<CommandSender, World> {

    private final Supplier<Server> server;

    /**
     * Creates the type.
     *
     * @param server the server the worlds are loaded on
     */
    public WorldType(Supplier<Server> server) {
        this.server = server;
    }

    @Override
    public Class<World> valueType() {
        return World.class;
    }

    @Override
    public ParseResult<World> parse(CommandSender sender, String input) {
        World world = server.get().getWorld(input);
        if (world == null) {
            return ParseResult.failure(BukkitMessageKeys.WORLD_NOT_FOUND, input);
        }
        return ParseResult.success(world);
    }

    @Override
    public List<Suggestion> suggest(CommandSender sender, String input) {
        return server.get().getWorlds().stream().map(world -> Suggestion.of(world.getName())).toList();
    }
}
