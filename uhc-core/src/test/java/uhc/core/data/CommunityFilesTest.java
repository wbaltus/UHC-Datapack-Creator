package uhc.core.data;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommunityFilesTest {

    /** Tests run in the folder of the module. */
    private final CommunityFiles real = new CommunityFiles(Path.of("..", "Files", "DIORITE"));

    @TempDir
    private Path folder;

    @Test
    void readsTheRealFiles() throws IOException {
        assertFalse(real.readSettings().communityName().isBlank());
        assertTrue(real.readPlayers().stream().anyMatch(PlayerData::participating));
        assertFalse(real.readSeasons().isEmpty());
        assertTrue(real.readControlPoints().size() >= 2);
        assertFalse(real.readQuotes().isEmpty());
        assertFalse(real.readConnections().isEmpty());
        real.readPreAssignedTeams();
    }

    @Test
    void writesConnectionsInTheSameFormat() throws IOException {
        final List<String> lines = Files.readAllLines(real.folder().resolve("playerConnections.txt"));
        assertEquals(lines.stream().filter(line -> !line.isBlank()).toList(),
                real.readConnections().stream().map(Connection::format).toList());
    }

    @Test
    void updatesConnections() throws IOException {
        Files.writeString(folder.resolve("playerConnections.txt"), "1,2,[13,45.1]\n1,3,[6]\n");
        final CommunityFiles files = new CommunityFiles(folder);
        final List<Connection> changes = List.of(
                new Connection(1, 2, List.of(13.0, 45.1, 62.0)), new Connection(2, 3, List.of(62.0)));

        files.updateConnections(changes, false);
        assertEquals("1,2,[13,45.1]\n1,3,[6]\n", Files.readString(folder.resolve("playerConnections.txt")));

        files.updateConnections(changes, true);
        assertEquals(List.of("1,2,[13,45.1,62]", "1,3,[6]", "2,3,[62]"),
                Files.readAllLines(folder.resolve("playerConnections.txt")));
    }

    @Test
    void errorsShowTheLineAndFile() throws IOException {
        Files.writeString(folder.resolve("players.txt"), "1,Snodog627,78\n");
        final IOException missing = assertThrows(IOException.class, () -> new CommunityFiles(folder).readPlayers());
        assertTrue(missing.getMessage().contains("1,Snodog627,78") && missing.getMessage().contains("players.txt"));

        Files.writeString(folder.resolve("players.txt"), "1,Snodog627,high,0,true\n");
        final IOException wrong = assertThrows(IOException.class, () -> new CommunityFiles(folder).readPlayers());
        assertTrue(wrong.getMessage().contains("high"));
    }

    @Test
    void everyControlPointHasABuildingInTheDatapack() throws IOException {
        final Path structures = Path.of("..", "uhc-plugin", "src", "main", "resources", "datapack", "data", "uhc", "structure");
        for (Building building : Building.values()) {
            assertTrue(Files.exists(structures.resolve(building.structure() + ".nbt")), building.structure());
        }
        assertEquals(Building.WATER, Building.forBiome("river"));
        assertEquals(Building.LEGACY, Building.forBiome("plains"));
    }
}
