package uhc.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import uhc.core.data.CommunityFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolsTest {

    private static final Path COMMUNITY = Path.of("..", "Files", "DIORITE");
    private static final Path STATISTICS = COMMUNITY.resolve("Statistics");
    private static final Path RESULTS = Path.of("src", "test", "resources", "S62.txt");

    private static final double ROUNDING = 1e-9;

    @TempDir
    private Path folder;

    @Test
    void calculatesTheRanksOfS62() throws IOException {
        final StatData data = untilS61();
        SeasonResults.read(RESULTS, PreviousNames.NONE).addTo(data);

        final StatData expected = StatData.load(STATISTICS.resolve("DataS62.txt"));
        assertEquals(expected.seasons, data.seasons);
        assertEquals(expected.players.size(), data.players.size());
        for (int i = 1; i <= expected.players.size(); i++) {
            final StatPlayer player = expected.player(i);
            final StatPlayer actual = data.player(i);
            assertEquals(player.name, actual.name);
            assertEquals(player.active, actual.active, player.name);
            assertEquals(player.rank, actual.rank, ROUNDING, player.name);
            assertEquals(player.survivalRate, actual.survivalRate, ROUNDING, player.name);
            assertArrayEquals(player.kills, actual.kills, ROUNDING, player.name);
            assertArrayEquals(player.position, actual.position, ROUNDING, player.name);
            assertArrayEquals(player.winner, actual.winner, ROUNDING, player.name);
            assertArrayEquals(player.rankHistory, actual.rankHistory, ROUNDING, player.name);
            assertArrayEquals(player.rankPosition, actual.rankPosition, ROUNDING, player.name);
            assertArrayEquals(player.performanceScore, actual.performanceScore, ROUNDING, player.name);
        }
        assertEquals(expected.connections.stream().map(Arrays::toString).toList(), data.connections.stream().map(Arrays::toString).toList());
    }

    /** DataS61.txt was made before later corrections, so only its players and the names of its seasons are used. */
    static StatData untilS61() throws IOException {
        final StatData old = StatData.load(STATISTICS.resolve("DataS61.txt"));
        return StatsUpdate.calculate(old, StatsUpdate.readReports(COMMUNITY, old));
    }

    @Test
    void refusesUnknownPlayersAndDoubleSeasons() throws IOException {
        final Path file = folder.resolve("results.txt");
        Files.writeString(file, Files.readString(RESULTS).replaceAll("new:AmericanHawk23\\R", ""));
        final SeasonResults typo = SeasonResults.read(file, PreviousNames.NONE);
        final StatData s61 = StatData.load(STATISTICS.resolve("DataS61.txt"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> typo.addTo(s61)).getMessage().contains("AmericanHawk23"));

        final StatData s62 = StatData.load(STATISTICS.resolve("DataS62.txt"));
        final SeasonResults results = SeasonResults.read(RESULTS, PreviousNames.NONE);
        assertThrows(IllegalArgumentException.class, () -> results.addTo(s62));
    }

    @Test
    void latestSeasonIsTheHighestNumber() throws IOException {
        for (String name : List.of("DataS9.txt", "DataS62.txt", "DataS61.txt", "Data.txt", "S70.txt")) Files.createFile(folder.resolve(name));
        assertEquals("DataS62.txt", StatData.latest(folder).getFileName().toString());
    }

    @Test
    void createsTeamsForThePlugin() throws IOException {
        for (String name : List.of("players.txt", "uhc_data.txt", "playerConnections.txt")) Files.copy(COMMUNITY.resolve(name), folder.resolve(name));
        Files.createFile(folder.resolve("preAssignedTeams.txt"));
        final CommunityFiles files = new CommunityFiles(folder);
        new TeamGenerator(files, StatData.load(STATISTICS.resolve("DataS62.txt"))).runAutomatic(false);

        final Set<String> names = new HashSet<>();
        final List<List<String>> teams = files.readTeams();
        teams.forEach(names::addAll);
        final List<String> expected = files.readPlayers().stream().filter(player -> player.participating()).map(player -> player.name()).toList();
        assertEquals(new HashSet<>(expected), names);
        assertEquals(expected.size(), teams.stream().mapToInt(List::size).sum());
        assertEquals(Files.readString(COMMUNITY.resolve("playerConnections.txt")), Files.readString(folder.resolve("playerConnections.txt")));
        assertFalse(files.readConnections().isEmpty());
    }

    @Test
    void drawsAllCharts() throws IOException {
        final StatData data = StatData.load(STATISTICS.resolve("DataS62.txt"));
        final java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(1200, 1000, java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (Chart chart : List.of(RankDisplay.create(data), ScoreStatistics.create(data), PlayersPerSeason.create(data), PlayerConnections.create(data))) {
            chart.setSize(1200, 1000);
            chart.paint(image.getGraphics());
        }
        assertFalse(RedditText.redditText(data).isEmpty());
        final List<String> post = List.of(RedditText.post(data).split("\n\n"));
        assertTrue(post.getFirst().startsWith("*Note: Results from Season 1-"));
        assertTrue(post.getLast().contains("BAAPABUGGETS"));
        assertFalse(post.getLast().contains("Arrownymes"), "Somebody who never played");
        assertFalse(ExportPlayerData.lines(data).isEmpty());
        assertFalse(ExportSeasonData.lines(data).isEmpty());
        assertFalse(ExportPlayerConnectivityData.lines(data).isEmpty());
    }
}
