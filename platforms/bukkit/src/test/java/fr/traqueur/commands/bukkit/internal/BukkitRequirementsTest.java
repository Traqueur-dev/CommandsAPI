package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.bukkit.BukkitMessageKeys;
import fr.traqueur.commands.bukkit.BukkitRequirements;
import fr.traqueur.commands.requirement.Requirement;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BukkitRequirementsTest {

    private final World overworld = world("world");
    private final World nether = world("world_nether");

    @Test
    void theWorldRequirementWantsAPlayerInTheWorld() {
        Requirement<CommandSender> inWorld = BukkitRequirements.inWorld(overworld);

        assertTrue(inWorld.test(playerAt(overworld, 0, 64, 0)));
        assertFalse(inWorld.test(playerAt(nether, 0, 64, 0)));
        assertFalse(inWorld.test(mock(ConsoleCommandSender.class)));
        assertEquals(BukkitMessageKeys.REQUIREMENT_WORLD.with("world", "world"), inWorld.failure(null));
    }

    @Test
    void theZoneRequirementIncludesBothCornersWhicheverWayTheyAreGiven() {
        Requirement<CommandSender> inZone = BukkitRequirements.inZone(
                new Location(overworld, 10, 70, 10), new Location(overworld, 0, 60, 0));

        assertTrue(inZone.test(playerAt(overworld, 0, 60, 0)));
        assertTrue(inZone.test(playerAt(overworld, 10, 70, 10)));
        assertFalse(inZone.test(playerAt(overworld, 11, 65, 5)));
        assertFalse(inZone.test(playerAt(nether, 5, 65, 5)));
        assertFalse(inZone.test(mock(ConsoleCommandSender.class)));
        assertEquals(BukkitMessageKeys.REQUIREMENT_ZONE.with("world", "world").with("from", "0, 60, 0")
                .with("to", "10, 70, 10"), inZone.failure(null));
    }

    @Test
    void theColumnZoneGoesFromTheBottomToTheTopOfTheWorld() {
        when(overworld.getMinHeight()).thenReturn(-64);
        when(overworld.getMaxHeight()).thenReturn(320);
        Requirement<CommandSender> inZone = BukkitRequirements.inZone(overworld, 0, 0, 10, 10);

        assertTrue(inZone.test(playerAt(overworld, 5, -64, 5)));
        assertTrue(inZone.test(playerAt(overworld, 5, 320, 5)));
    }

    @Test
    void theCornersOfAZoneMustShareAWorld() {
        assertThrows(IllegalArgumentException.class, () -> BukkitRequirements.inZone(
                new Location(overworld, 0, 0, 0), new Location(nether, 1, 1, 1)));
    }

    private static World world(String name) {
        World world = mock(World.class);
        when(world.getName()).thenReturn(name);
        return world;
    }

    private static Player playerAt(World world, int x, int y, int z) {
        Player player = mock(Player.class);
        when(player.getWorld()).thenReturn(world);
        when(player.getLocation()).thenReturn(new Location(world, x, y, z));
        return player;
    }
}
