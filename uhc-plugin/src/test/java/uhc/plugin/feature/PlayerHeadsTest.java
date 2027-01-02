package uhc.plugin.feature;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import uhc.core.data.CommunityFiles;
import uhc.plugin.Community;
import uhc.plugin.Game;
import uhc.plugin.GameState;
import uhc.plugin.GameState.HeadPlace;
import uhc.plugin.PluginSettings;
import uhc.plugin.Scores;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The simulated world is flat, with grass at a height of 4. */
class PlayerHeadsTest {

    private WorldMock world;
    private PlayerMock player;
    private Game game;

    @BeforeEach
    void startServer() throws IOException {
        final ServerMock server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        player = server.addPlayer("yellow1");
        final Plugin plugin = MockBukkit.createMockPlugin();
        final Community community = Community.read(new CommunityFiles(Path.of("..", "Files", "DIORITE")));
        game = new Game(plugin, PluginSettings.read(new YamlConfiguration()), community, new Scores(), new GameState());
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    private void die(double x, double y, double z) {
        game.heads().place(player.getPlayerProfile(), new Location(world, x, y, z, 90, 0));
    }

    private void assertHeadAt(int x, int y, int z) {
        assertEquals(Material.NETHER_BRICK_FENCE, world.getBlockAt(x, y, z).getType());
        assertEquals(Material.PLAYER_HEAD, world.getBlockAt(x, y + 1, z).getType());
    }

    @Test
    void headStandsOnAFence() {
        die(0.5, 5, 0.5);
        assertHeadAt(0, 5, 0);
        assertEquals(List.of(new HeadPlace("world", 0, 5, 0)), game.state().heads);
    }

    @Test
    void headIsOnTheGroundAfterADeathInTheAir() {
        die(0.5, 20, 0.5);
        assertHeadAt(0, 5, 0);
    }

    @Test
    void twoHeadsAtTheSamePlaceStandNextToEachOther() {
        die(0.5, 5, 0.5);
        die(0.5, 5, 0.5);
        assertEquals(2, game.state().heads.size());
        for (HeadPlace place : game.state().heads) {
            assertHeadAt(place.x(), place.y(), place.z());
        }
    }

    @Test
    void headDoesNotBlockTheLightOfAControlPoint() {
        final var beacon = game.community().controlPoints().getFirst().location();
        die(beacon.x() + 0.5, 5, beacon.z() + 0.5);
        final HeadPlace place = game.state().heads.getFirst();
        assertHeadAt(place.x(), place.y(), place.z());
        assertTrue(place.x() != beacon.x() || place.z() != beacon.z());
    }

    @Test
    void headDropsWithoutRoom() {
        for (int x = -5; x <= 5; x++) {
            for (int y = 5; y <= 15; y++) {
                for (int z = -5; z <= 5; z++) world.getBlockAt(x, y, z).setType(Material.STONE);
            }
        }
        die(0.5, 10, 0.5);
        assertEquals(List.of(), game.state().heads);
        assertEquals(1, world.getEntitiesByClass(Item.class).size());
    }

    @Test
    void headLooksTheSameWayAsThePlayer() {
        // Rotation 0 of a head looks north, and yaw 0 of a player looks south
        assertEquals(8, PlayerHeads.rotation(0));
        assertEquals(12, PlayerHeads.rotation(90));
        assertEquals(0, PlayerHeads.rotation(180));
        assertEquals(0, PlayerHeads.rotation(-180));
        assertEquals(4, PlayerHeads.rotation(-90));
    }

    @Test
    void directionIsRoundedToTheNearest() {
        assertEquals(8, PlayerHeads.rotation(11));
        assertEquals(9, PlayerHeads.rotation(12));
        assertEquals(8, PlayerHeads.rotation(-11));
        assertEquals(7, PlayerHeads.rotation(-12));
        assertEquals(0, PlayerHeads.rotation(179));
        assertEquals(0, PlayerHeads.rotation(-179));
    }

    @Test
    void yawMayBeMoreThanOneTurn() {
        assertEquals(12, PlayerHeads.rotation(90 + 360));
        assertEquals(12, PlayerHeads.rotation(90 - 720));
    }
}
