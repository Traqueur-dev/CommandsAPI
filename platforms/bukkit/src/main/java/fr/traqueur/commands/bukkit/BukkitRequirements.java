package fr.traqueur.commands.bukkit;

import fr.traqueur.commands.bukkit.internal.WorldRequirement;
import fr.traqueur.commands.bukkit.internal.ZoneRequirement;
import fr.traqueur.commands.requirement.Requirement;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

import java.util.Objects;

/** The requirements of the Bukkit platform. Each one refuses the senders that are not players. */
public final class BukkitRequirements {

    private BukkitRequirements() {
    }

    /**
     * The sender is a player in a world.
     *
     * @param world the name of the world
     * @return the requirement, failing with {@link BukkitMessageKeys#REQUIREMENT_WORLD}
     */
    public static Requirement<CommandSender> inWorld(String world) {
        return new WorldRequirement(Objects.requireNonNull(world, "world"));
    }

    /**
     * The sender is a player in a world.
     *
     * @param world the world
     * @return the requirement, failing with {@link BukkitMessageKeys#REQUIREMENT_WORLD}
     */
    public static Requirement<CommandSender> inWorld(World world) {
        return inWorld(world.getName());
    }

    /**
     * The sender is a player inside the box of blocks between two corners, both included.
     *
     * @param corner   a corner
     * @param opposite the opposite corner, in the same world
     * @return the requirement, failing with {@link BukkitMessageKeys#REQUIREMENT_ZONE}
     * @throws IllegalArgumentException if a corner has no world, or the corners are in different worlds
     */
    public static Requirement<CommandSender> inZone(Location corner, Location opposite) {
        World world = corner.getWorld();
        if (world == null || opposite.getWorld() == null) {
            throw new IllegalArgumentException("The corners of a zone need a world");
        }
        if (!world.getName().equals(opposite.getWorld().getName())) {
            throw new IllegalArgumentException("The corners of a zone must be in the same world, not in "
                    + world.getName() + " and " + opposite.getWorld().getName());
        }
        return new ZoneRequirement(world.getName(), corner.getBlockX(), corner.getBlockY(), corner.getBlockZ(),
                opposite.getBlockX(), opposite.getBlockY(), opposite.getBlockZ());
    }

    /**
     * The sender is a player inside the columns of blocks between two corners, from the bottom of the world to its
     * top.
     *
     * @param world the world
     * @param x1    the x of a corner
     * @param z1    the z of a corner
     * @param x2    the x of the opposite corner
     * @param z2    the z of the opposite corner
     * @return the requirement, failing with {@link BukkitMessageKeys#REQUIREMENT_ZONE}
     */
    public static Requirement<CommandSender> inZone(World world, int x1, int z1, int x2, int z2) {
        return new ZoneRequirement(world.getName(), x1, world.getMinHeight(), z1, x2, world.getMaxHeight(), z2);
    }
}
