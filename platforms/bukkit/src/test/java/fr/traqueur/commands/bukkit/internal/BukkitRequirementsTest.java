package fr.traqueur.commands.bukkit.internal;

import fr.traqueur.commands.bukkit.BukkitMessageKeys;
import fr.traqueur.commands.bukkit.BukkitRequirements;
import fr.traqueur.commands.requirement.Requirement;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BukkitRequirementsTest {

    private ServerMock server;
    private World overworld;
    private World nether;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        overworld = server.addSimpleWorld("world");
        nether = server.addSimpleWorld("world_nether");
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void theWorldRequirementWantsAPlayerInTheWorld() {
        Requirement<CommandSender> inWorld = BukkitRequirements.inWorld(overworld);

        assertTrue(inWorld.test(playerAt(overworld, 0, 64, 0)));
        assertFalse(inWorld.test(playerAt(nether, 0, 64, 0)));
        assertFalse(inWorld.test(server.getConsoleSender()));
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
        assertFalse(inZone.test(server.getConsoleSender()));
        assertEquals(BukkitMessageKeys.REQUIREMENT_ZONE.with("world", "world").with("from", "0, 60, 0")
                .with("to", "10, 70, 10"), inZone.failure(null));
    }

    @Test
    void theColumnZoneGoesFromTheBottomToTheTopOfTheWorld() {
        Requirement<CommandSender> inZone = BukkitRequirements.inZone(overworld, 0, 0, 10, 10);

        assertTrue(inZone.test(playerAt(overworld, 5, overworld.getMinHeight(), 5)));
        assertTrue(inZone.test(playerAt(overworld, 5, overworld.getMaxHeight(), 5)));
    }

    @Test
    void theCornersOfAZoneMustShareAWorld() {
        assertThrows(IllegalArgumentException.class, () -> BukkitRequirements.inZone(
                new Location(overworld, 0, 0, 0), new Location(nether, 1, 1, 1)));
    }

    private Player playerAt(World world, int x, int y, int z) {
        PlayerMock player = server.addPlayer();
        player.setLocation(new Location(world, x, y, z));
        return player;
    }
}
