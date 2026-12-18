package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.bukkit.BukkitMessageKeys;
import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.requirement.Requirement;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** The sender is a player in a world, named so that the requirement holds when the world is reloaded. */
public final class WorldRequirement implements Requirement<CommandSender> {

    private final String world;

    /**
     * Creates the requirement.
     *
     * @param world the name of the world
     */
    public WorldRequirement(String world) {
        this.world = world;
    }

    @Override
    public boolean test(CommandSender sender) {
        return sender instanceof Player player && player.getWorld().getName().equals(world);
    }

    @Override
    public String name() {
        return "in world " + world;
    }

    @Override
    public Message failure(CommandSender sender) {
        return BukkitMessageKeys.REQUIREMENT_WORLD.with("world", world);
    }
}
