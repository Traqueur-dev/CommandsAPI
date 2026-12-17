package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.bukkit.BukkitMessageKeys;
import fr.traqueur.commands.message.Message;
import fr.traqueur.commands.requirement.Requirement;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** The sender is a player inside a box of blocks, both corners included. */
public final class ZoneRequirement implements Requirement<CommandSender> {

    private final String world;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;

    /**
     * Creates the requirement.
     *
     * @param world the name of the world of the box
     * @param x1    the x of a corner
     * @param y1    the y of a corner
     * @param z1    the z of a corner
     * @param x2    the x of the opposite corner
     * @param y2    the y of the opposite corner
     * @param z2    the z of the opposite corner
     */
    public ZoneRequirement(String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.world = world;
        this.minX = Math.min(x1, x2);
        this.minY = Math.min(y1, y2);
        this.minZ = Math.min(z1, z2);
        this.maxX = Math.max(x1, x2);
        this.maxY = Math.max(y1, y2);
        this.maxZ = Math.max(z1, z2);
    }

    @Override
    public boolean test(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            return false;
        }
        Location location = player.getLocation();
        return location.getWorld() != null && location.getWorld().getName().equals(world)
                && between(location.getBlockX(), minX, maxX)
                && between(location.getBlockY(), minY, maxY)
                && between(location.getBlockZ(), minZ, maxZ);
    }

    @Override
    public String name() {
        return "in zone " + world + " " + corner(minX, minY, minZ) + " to " + corner(maxX, maxY, maxZ);
    }

    @Override
    public Message failure(CommandSender sender) {
        return BukkitMessageKeys.REQUIREMENT_ZONE.with("world", world)
                .with("from", corner(minX, minY, minZ))
                .with("to", corner(maxX, maxY, maxZ));
    }

    private static boolean between(int value, int min, int max) {
        return value >= min && value <= max;
    }

    private static String corner(int x, int y, int z) {
        return x + ", " + y + ", " + z;
    }
}
