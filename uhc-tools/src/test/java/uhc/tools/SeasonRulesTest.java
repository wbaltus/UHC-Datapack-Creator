package uhc.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import uhc.core.data.CommunityFiles;
import uhc.tools.SeasonReport.Death;
import uhc.tools.SeasonResults.Result;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Seasons with a rule, and players with another name. */
class SeasonRulesTest {

    private static final Path COMMUNITY = Path.of("..", "Files", "DIORITE");
    private static final List<String> MATCH = List.of("season:S63", "date:2026-05-30",
            "team:Yellow,Snodog627,Vogelfan", "team:Blue,YeetFrog,Bredark", "traitor:-", "iron:-", "new:-",
            "death:YeetFrog,Snodog627", "death:Bredark,Vogelfan", "victory:last_alive,Yellow");

    @TempDir
    private Path folder;

    private static StatData latest() throws IOException {
        return StatData.load(COMMUNITY.resolve("Statistics/DataS62.txt"));
    }

    private static PreviousNames names() throws IOException {
        return PreviousNames.read(new CommunityFiles(COMMUNITY), latest());
    }

    private SeasonReport read(List<String> lines, String... extra) throws IOException {
        final Path file = folder.resolve("S63.txt");
        Files.write(file, Stream.concat(Stream.of(extra), lines.stream()).toList());
        return SeasonReport.read(file, names());
    }

    private static Result result(SeasonReport report, String player) {
        return report.toResults().results().stream().filter(result -> result.name().equals(player)).findFirst().orElseThrow();
    }

    private static StatPlayer player(StatData data, String name) {
        return data.players.stream().filter(player -> player.name.equals(name)).findFirst().orElseThrow();
    }

    // ---- Rules ----

    @Test
    void withoutAWinnerThePositionsAreKept() throws IOException {
        final SeasonReport normal = read(MATCH);
        final SeasonReport report = read(MATCH, "rule:no_winner");
        assertEquals(List.of("Snodog627", "Vogelfan"), normal.winners());
        assertEquals(List.of(), report.winners());
        for (String player : report.players()) {
            assertEquals(result(normal, player).position(), result(report, player).position());
            assertFalse(result(report, player).won());
        }

        final StatData data = latest();
        report.toResults().addTo(data);
        // No points for the win: one of two kills, in a match with four players
        assertEquals(0.5 * 0.5 * 4 + 1, player(data, "Snodog627").performanceScore[data.seasons.size() - 1], 1e-9);
    }

    @Test
    void aDisqualifiedPlayerGetsNoPoints() throws IOException {
        final SeasonReport report = read(MATCH, "rule:disqualified:Snodog627");
        assertEquals(List.of("Vogelfan"), report.winners());
        assertEquals(new Result("Snodog627", "Yellow", 0, 4, false), result(report, "Snodog627"));
        assertEquals(new Result("YeetFrog", "Blue", 0, 3, false), result(report, "YeetFrog"));

        final StatData data = latest();
        final int last = data.seasons.size();
        report.toResults().addTo(data);
        assertEquals(0, player(data, "Snodog627").performanceScore[last]);
        assertEquals(1, player(data, "Snodog627").participation[last]);
    }

    @Test
    void killsOfADisqualifiedPlayerAreOnlyInTheDeathTracker() throws IOException {
        final StatsPost post = new RedditFiles(COMMUNITY).readStats();
        post.add(read(MATCH, "rule:disqualified:Snodog627"));
        assertTrue(post.deaths().get("YeetFrog").getFirst().endsWith("S63: Snodog627\\*\\*"));
        assertTrue(post.ranked("Most deadly").stream().noneMatch(entry -> entry.items().contains("YeetFrog (S63)")));
        assertEquals("Vogelfan (1 kill)", post.seasons("Most Kills").get("63"));
        assertEquals("Vogelfan (W)", post.seasons("First Blood").get("63"));
    }

    @Test
    void aSeasonWithoutRanksChangesNothingForPlayers() throws IOException {
        final StatData data = latest();
        final int last = data.seasons.size();
        read(MATCH, "rule:no_ranks").toResults().addTo(data);
        final StatPlayer player = player(data, "Snodog627");
        assertEquals(0, player.participation[last]);
        assertEquals(0, player.kills[last]);
        assertTrue(Double.isNaN(player.position[last]));

        // Values that are in the file anyway do not count either
        final double rank = player.rank;
        player.participation[last] = 1;
        player.kills[last] = 5;
        player.position[last] = 1;
        RankDetermine.rankDetermine(data);
        assertEquals(rank, player.rank, 1e-9);
    }

    @Test
    void rulesAreSavedAndWrongRulesAreRefused() throws IOException {
        final SeasonReport report = read(MATCH, "rule:no_winner,disqualified:Snodog627");
        assertTrue(report.toLines(Map.of()).contains("rule:no_winner,disqualified:Snodog627"));
        final StatData data = latest();
        report.toResults().addTo(data);
        final Path file = folder.resolve("DataS63.txt");
        data.save(file);
        assertEquals(data.seasons, StatData.load(file).seasons);

        assertThrows(IOException.class, () -> read(MATCH, "rule:no_winer"));
        assertThrows(IOException.class, () -> read(MATCH, "rule:disqualified:Kalazniq"));
        Files.writeString(file, Files.readString(file).replace("disqualified:Snodog627", "disqualified:Snodog"));
        assertThrows(IOException.class, () -> StatData.load(file));
    }

    /** These rules were decided by the community. */
    @Test
    void seasonsOfTheCommunityHaveTheirRules() throws IOException {
        final List<String> rules = latest().seasons.stream().filter(season -> !season.rules().format().isEmpty())
                .map(season -> season.name() + ":" + String.join(",", season.rules().format())).toList();
        assertEquals(List.of("S10:no_ranks", "S45B:no_winner", "S55:no_ranks", "S58:no_winner,disqualified:ANDRIQS"), rules);
    }

    // ---- The end of a match ----

    @Test
    void theLastKillOnATeammateIsNotTracked() throws IOException {
        final List<String> end = new ArrayList<>(MATCH);
        end.add("death:Vogelfan,Snodog627");
        final SeasonReport report = read(end);
        assertEquals(List.of("YeetFrog", "Bredark"), report.trackedDeaths().stream().map(Death::victim).toList());
        final StatsPost post = new RedditFiles(COMMUNITY).readStats();
        post.add(report);
        assertEquals("Bredark", post.seasons("Last Death").get("63"));
        assertTrue(post.deaths().get("Vogelfan").stream().noneMatch(deaths -> deaths.contains("S63")));
        assertTrue(post.ranked("Most deadly").stream().noneMatch(entry -> entry.items().contains("Vogelfan (S63)")));

        // A later death without a killer does not change that
        end.add("death:Snodog627,Gravity");
        assertEquals(List.of("YeetFrog", "Bredark", "Snodog627"), read(end).trackedDeaths().stream().map(Death::victim).toList());
    }

    @Test
    void otherKillsAtTheEndAreTracked() throws IOException {
        final List<String> end = new ArrayList<>(MATCH);
        end.add("death:Vogelfan,Snodog627");
        end.set(end.indexOf("traitor:-"), "traitor:Snodog627");
        assertEquals(3, read(end).trackedDeaths().size(), "A traitor kill");

        // Before the victory, the death decides the position
        final List<String> before = new ArrayList<>(MATCH);
        before.add(before.size() - 1, "death:Vogelfan,Snodog627");
        assertEquals(3, read(before).trackedDeaths().size());
    }

    @Test
    void teamKillsAreOnlyDeaths() throws IOException {
        final List<String> match = new ArrayList<>(MATCH);
        match.set(match.indexOf("death:YeetFrog,Snodog627"), "death:YeetFrog,Bredark");
        final StatsPost post = new RedditFiles(COMMUNITY).readStats();
        post.add(read(match));
        assertTrue(post.deaths().get("YeetFrog").getFirst().endsWith("S63: Bredark (Team kill)"));
        assertTrue(post.ranked("Most deadly").stream().noneMatch(entry -> entry.items().contains("YeetFrog (S63)")));
        assertEquals("Vogelfan (W)", post.seasons("First Blood").get("63"));
    }

    // ---- Previous names ----

    @Test
    void readsPreviousNames() throws IOException {
        final SeasonReport report = read(MATCH.stream().map(line -> line.replace("YeetFrog", "Xx__HexGamer__xX")
                .replace("death:Bredark,Vogelfan", "death:Bredark,ICEturbo's Wolf")).toList());
        assertEquals(List.of("_HexGamer", "Bredark"), report.teams.get("Blue"));
        assertEquals(new Death("_HexGamer", "Snodog627", false), report.deaths.getFirst());
        assertEquals("Vogelfan", report.killer(report.deaths.getLast()));
    }

    /** A line can have more than one old name. */
    @Test
    void readsAllPreviousNames() throws IOException {
        assertEquals("ThurianBodan", names().toCurrent("ThurianBohan"));
        assertEquals("ThurianBodan", names().toCurrent("Furrian78"));
    }

    // ---- Files in Seasons ----

    @Test
    void theStatisticsFollowTheFilesOfSeasons() throws IOException {
        assertEquals(List.of(), new StatsUpdate(COMMUNITY).changedFiles(), "A file in Seasons is different from the statistics. Use the command update-stats");
    }

    @Test
    void aCorrectionInASeasonChangesAllStatistics() throws IOException {
        try (Stream<Path> files = Files.walk(COMMUNITY)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                final Path target = folder.resolve(COMMUNITY.relativize(file));
                Files.createDirectories(target.getParent());
                Files.copy(file, target);
            }
        }
        final Path season = folder.resolve("Seasons/S40.txt");
        Files.writeString(season, Files.readString(season).replace("death:Snodog627,_HexGamer", "death:Snodog627,viccietors"));
        final StatsUpdate update = new StatsUpdate(folder);
        assertFalse(update.changedFiles().isEmpty());
        update.save();
        assertEquals(List.of(), new StatsUpdate(folder).changedFiles());

        final StatData data = StatData.load(folder.resolve("Statistics/DataS62.txt"));
        final int index = data.seasons.stream().map(StatSeason::name).toList().indexOf("S40");
        assertEquals(1, player(data, "viccietors").kills[index]);
        assertEquals(2, player(data, "_HexGamer").kills[index]);
        final StatsPost post = new RedditFiles(folder).readStats();
        assertEquals("TheDinoGame (3 kills)", post.seasons("Most Kills").get("40"));
        assertTrue(post.deaths().get("Snodog627").getFirst().contains("S40: viccietors,"));
        // A note that somebody wrote is still there
        assertTrue(post.deaths().get("Tiba101").getFirst().contains("S10: Gravity\\*,"));
    }
}
