package uhc.tools;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import uhc.core.data.CommunityFiles;
import uhc.core.data.LogEvent;
import uhc.core.data.PlayerData;
import uhc.tools.SeasonReport.Death;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** From the server log to the files of the community. */
class SeasonTest {

    private static final Path COMMUNITY = Path.of("..", "Files", "DIORITE");
    private static final Path S51 = Path.of("src", "test", "resources", "S51.txt");
    private static final Path S52 = Path.of("src", "test", "resources", "S52.txt");

    /** Two teams of two. Yellow wins, and has a traitor. */
    private static final List<String> LOG = List.of(
            "event=start season=63 time=0 date=2026-05-30 test=false",
            "event=join season=63 time=0 player=Snodog627 team=yellow",
            "event=join season=63 time=0 player=Newcomer team=yellow",
            "event=join season=63 time=0 player=Vogelfan team=dark_red",
            "event=join season=63 time=0 player=YeetFrog team=dark_red",
            "event=join season=63 time=0 player=Bredark team=blue",
            "event=death season=63 time=100 player=Vogelfan killer=Snodog627 cause=player final=false",
            "event=leave season=63 time=1300 player=Bredark",
            "event=leave season=63 time=1310 player=Vogelfan",
            "event=join season=63 time=1320 player=Vogelfan team=dark_red",
            "event=iron_man season=63 time=1400 player=Newcomer",
            "event=death season=63 time=1500 player=YeetFrog killer=Snodog627 cause=wolf final=true",
            "event=death season=63 time=2500 player=Vogelfan killer=Newcomer cause=lava final=true",
            "event=traitors season=63 time=2501 players=Snodog627",
            "event=victory season=63 time=2501 type=last_alive winner=yellow alive=Snodog627,Newcomer",
            "event=leave season=63 time=2600 player=Newcomer",
            "event=death season=63 time=2700 player=Newcomer killer= cause=outside_border final=true",
            "event=stop season=63 time=2800");

    @TempDir
    private Path folder;

    @BeforeEach
    void copyFiles() throws IOException {
        try (Stream<Path> files = Files.walk(COMMUNITY)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                final Path target = folder.resolve(COMMUNITY.relativize(file));
                Files.createDirectories(target.getParent());
                Files.copy(file, target);
            }
        }
    }

    private static List<String> asLog(List<String> events) {
        return events.stream().map(event -> "[17:14:16] [Server thread/INFO]: [UHC] " + event).toList();
    }

    private Path writeLogs(List<String> old, List<String> latest) throws IOException {
        final Path logs = Files.createDirectory(folder.resolve("logs"));
        try (OutputStream output = new GZIPOutputStream(Files.newOutputStream(logs.resolve("2026-05-30-10.log.gz")))) {
            output.write(String.join("\n", asLog(old)).getBytes(StandardCharsets.UTF_8));
        }
        Files.write(logs.resolve("latest.log"), asLog(latest));
        return logs;
    }

    private static SeasonReport report() {
        final SeasonReport report = MatchLogReader.matches(LOG.stream()
                .map(line -> LogEvent.parse(asLog(List.of(line)).getFirst()).orElseThrow()).toList()).getFirst().report();
        report.newPlayers.add("Newcomer");
        return report;
    }

    // ---- Log ----

    @Test
    void readsAMatchThatContinuesAfterARestart() throws IOException {
        final Path logs = writeLogs(LOG.subList(0, 11), LOG.subList(11, LOG.size()));
        // The numbers of the logs are not sorted as text: 9 comes before 10
        try (OutputStream output = new GZIPOutputStream(Files.newOutputStream(logs.resolve("2026-05-30-9.log.gz")))) {
            output.write((asLog(List.of(LOG.getFirst())).getFirst() + "\n[17:14:16] [Server thread/INFO]: \u00e9").getBytes(StandardCharsets.ISO_8859_1));
        }
        final List<MatchLogReader.Match> matches = MatchLogReader.read(logs);
        assertEquals(2, matches.size());
        final MatchLogReader.Match match = MatchLogReader.choose(matches, null);
        final SeasonReport report = match.report();

        assertEquals("S63", report.season);
        assertEquals(Map.of("Yellow", List.of("Snodog627", "Newcomer"), "Dark Red", List.of("Vogelfan", "YeetFrog"), "Blue", List.of("Bredark")),
                report.teams);
        assertEquals(List.of(
                new Death("Bredark", "Retirement", false),
                new Death("YeetFrog", "Snodog627's Wolf", false),
                new Death("Vogelfan", "Newcomer", false),
                new Death("Newcomer", "World Border", true)), report.deaths);
        assertEquals(List.of("Newcomer"), report.winners());
        assertEquals(new HashSet<>(List.of("Bredark", "Vogelfan")), match.notes().keySet());
    }

    @Test
    void skipsTestsAndMatchesWithoutAVictory() throws IOException {
        final List<String> test = LOG.stream().map(line -> line.replace("test=false", "test=true")).toList();
        final List<String> restarted = new ArrayList<>(LOG);
        restarted.addAll(LOG.subList(0, 7));
        final List<MatchLogReader.Match> matches = MatchLogReader.read(writeLogs(restarted, test));
        assertEquals(3, matches.size());
        assertEquals(matches.getFirst(), MatchLogReader.choose(matches, "S63"));
        assertThrows(IllegalArgumentException.class, () -> MatchLogReader.choose(matches, "S64"));
        assertThrows(IllegalArgumentException.class, () -> MatchLogReader.choose(matches.subList(2, 3), null));
    }

    @Test
    void newPlayersFollowTheOrderOfPlayersFile() throws IOException {
        final SeasonReport report = report();
        report.newPlayers.clear();
        report.teams.put("Pink", List.of("Third", "First"));
        MatchLogReader.findNewPlayers(report, StatData.load(folder.resolve("Statistics/DataS62.txt")),
                List.of(new PlayerData(100, "Newcomer", 0, 0, true), new PlayerData(99, "First", 0, 0, true)));
        assertEquals(List.of("First", "Newcomer", "Third"), report.newPlayers);
    }

    // ---- Results ----

    @Test
    void calculatesTheResultsOfS51() throws IOException {
        final StatData data = StatData.load(COMMUNITY.resolve("Statistics/DataS62.txt"));
        final int season = data.seasons.stream().map(StatSeason::name).toList().indexOf("S51");
        // This player has another name in the statistics
        final Map<String, String> names = Map.of("ICEturbo", "Vogelfan");
        final SeasonResults results = SeasonReport.read(S51).toResults();
        assertEquals(data.seasons.get(season).players(), results.results().size());
        assertEquals(data.seasons.get(season).teamAmount(), results.results().stream().filter(SeasonResults.Result::won).count());
        for (SeasonResults.Result result : results.results()) {
            final StatPlayer player = data.players.stream()
                    .filter(other -> other.name.equals(names.getOrDefault(result.name(), result.name()))).findFirst().orElseThrow();
            assertEquals(player.position[season], result.position(), result.name());
            assertEquals(player.kills[season], result.kills(), result.name());
            assertEquals(player.winner[season] == 1, result.won(), result.name());
        }
    }

    @Test
    void teamKillsOnlyCountForTraitors() {
        final SeasonReport report = report();
        report.deaths.clear();
        report.deaths.add(new Death("Newcomer", "Snodog627", false));
        report.deaths.add(new Death("Vogelfan", "YeetFrog", false));
        assertEquals(1, report.kills("Snodog627", false));
        assertEquals(0, report.kills("YeetFrog", true));
        assertTrue(report.isTraitorKill(report.deaths.getFirst()));
        assertTrue(report.isTeamKill(report.deaths.getLast()));
    }

    @Test
    void readsItsOwnFileAndRefusesMistakes() throws IOException {
        final Path file = folder.resolve("S63.txt");
        final List<String> lines = report().toLines(Map.of("YeetFrog", "Check this"));
        Files.write(file, lines);
        assertEquals(lines, SeasonReport.read(file).toLines(Map.of("YeetFrog", "Check this")));

        final String text = String.join("\n", lines);
        for (String wrong : List.of(text.replace("death:Vogelfan", "death:Vogelfn"), text.replace("death:Vogelfan", "death:YeetFrog"),
                text.replace("last_alive,Yellow", "last_alive,Yelow"), text.replace("traitor:", "traitr:"), text.replace("season:S63", "season:63"))) {
            Files.writeString(file, wrong);
            assertThrows(IOException.class, () -> SeasonReport.read(file), wrong);
        }
    }

    // ---- Files ----

    /** Removes S52 from the post, and adds it again from the report. */
    @Test
    void writesTheSamePostAsTheCommunity() throws IOException {
        final String original = Files.readString(COMMUNITY.resolve("Reddit/stats.txt")).replace("\r\n", "\n");
        final Pattern list = Pattern.compile("\\*\\*(\\d+\\w\\w-)?(.+?)(?: \\((\\d+)\\))?:\\*\\* (.*)");
        final List<String> without = new ArrayList<>();
        for (String line : original.split("\n\n")) {
            if (line.startsWith("**Season 52:")) continue;
            final Matcher matcher = list.matcher(line);
            if (line.startsWith("**Season") || !matcher.matches() || !line.contains("S52")) {
                without.add(line);
                continue;
            }
            final List<String> items = Stream.of(matcher.group(4).split(", ")).filter(item -> !item.contains("S52")).toList();
            if (items.isEmpty()) continue;
            final int removed = matcher.group(4).split(", ").length - items.size();
            final String count = matcher.group(3) == null ? "" : " (" + (Integer.parseInt(matcher.group(3)) - removed) + ")";
            without.add("**" + (matcher.group(1) == null ? "" : matcher.group(1)) + matcher.group(2) + count + ":** " + String.join(", ", items));
        }
        final StatsPost post = new StatsPost(String.join("\n\n", without));
        assertEquals("51", post.lastSeason());
        post.add(SeasonReport.read(S52));
        assertEquals("52", post.lastSeason());
        // The post forgets the kill on Snodog627 and the death of ICEturbo
        final List<String> expected = new ArrayList<>();
        for (String line : original.split("\n\n")) {
            expected.add(line.startsWith("**2nd-TheDinoGame (49):") ? line.replace("(49)", "(50)") + ", Snodog627 (S52)\\*\\*\\*" : line);
        }
        expected.add("**ICEturbo:** S52: TheDinoGame");
        final List<String> actual = List.of(post.text().split("\n\n"));
        assertEquals(List.of(), expected.stream().filter(line -> !actual.contains(line)).toList());
        assertEquals(List.of(), actual.stream().filter(line -> !expected.contains(line)).toList());
        assertEquals(expected.size(), actual.size());
    }

    @Test
    void updatesAllFiles() throws IOException {
        final SeasonUpdate update = new SeasonUpdate(folder, StatData.load(folder.resolve("Statistics/DataS62.txt")), report());
        assertEquals(Files.readString(COMMUNITY.resolve("players.txt")), Files.readString(folder.resolve("players.txt")), "Nothing changes before saving");
        assertEquals(2, update.warnings().size(), String.join("\n", update.warnings()));
        update.save();

        final CommunityFiles files = new CommunityFiles(folder);
        final StatData data = StatData.load(folder.resolve("Statistics/DataS63.txt"));
        final List<PlayerData> players = files.readPlayers();
        assertEquals("S63", data.seasons.getLast().name());
        assertEquals(new CommunityFiles(COMMUNITY).readPlayers().size() + 1, players.size());
        final PlayerData traitor = players.getFirst();
        assertEquals(63, traitor.lastTraitor());
        assertEquals(Math.round(data.player(1).rank), traitor.rank());
        assertEquals("Newcomer", data.player(players.getLast().id()).name);
        assertEquals(63, files.readSeasons().getLast().id());
        final int newcomer = players.getLast().id();
        assertTrue(files.readConnections().stream().anyMatch(connection -> connection.player1() == 1 && connection.player2() == newcomer
                && connection.seasons().equals(List.of(63.0))));

        final String stats = Files.readString(folder.resolve("Reddit/stats.txt"));
        assertTrue(stats.contains("\r\n\r\n**Season 63:** **Newcomer**\r\n"));
        assertTrue(stats.contains("**YeetFrog:** S63: Snodog627's Wolf\r\n"));
        assertFalse(stats.replace("\r\n", "").contains("\n"));
        final String rankings = Files.readString(folder.resolve("Reddit/rankings.txt"));
        assertTrue(rankings.startsWith("*Note: Results from Season 1-") && rankings.contains("Newcomer") && rankings.contains("**No longer classified: "));

        final StatData latest = StatData.load(folder.resolve("Statistics/DataS62.txt"));
        assertThrows(IOException.class, () -> new SeasonUpdate(folder, latest, report()));
    }

    @Test
    void refusesANewPlayerWithTheWrongIdentifier() throws IOException {
        final SeasonReport report = report();
        Files.writeString(folder.resolve("players.txt"), Files.readString(folder.resolve("players.txt")) + "\n101,Newcomer,20,0,true");
        final StatData data = StatData.load(folder.resolve("Statistics/DataS62.txt"));
        assertThrows(IllegalArgumentException.class, () -> new SeasonUpdate(folder, data, report));
    }
}
