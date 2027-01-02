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
    private static final Path S62 = Path.of("src", "test", "resources", "S62-report.txt");

    /** It is written after 5 minutes, with the time at which the player left. */
    private static final String RETIREMENT = "event=retirement season=63 time=1300 player=Bredark";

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
            RETIREMENT,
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

    private static List<Death> deaths(List<String> log) {
        return MatchLogReader.matches(log.stream().map(line -> LogEvent.parse(asLog(List.of(line)).getFirst()).orElseThrow()).toList())
                .getFirst().report().deaths;
    }

    /** Somebody who returns after a retirement is a spectator. */
    @Test
    void retirementIsFinal() {
        final List<String> log = new ArrayList<>(LOG);
        log.add(log.indexOf(RETIREMENT) + 1, "event=join season=63 time=1700 player=Bredark team=blue");
        assertEquals(new Death("Bredark", "Retirement", false), deaths(log).getFirst());
    }

    @Test
    void playersWhoReturnInTimeDoNotRetire() {
        final List<String> log = new ArrayList<>(LOG);
        log.set(log.indexOf(RETIREMENT), "event=join season=63 time=1550 player=Bredark team=blue");
        log.replaceAll(line -> line.replace("alive=Snodog627,Newcomer", "alive=Snodog627,Newcomer,Bredark"));
        assertTrue(deaths(log).stream().noneMatch(death -> death.cause().equals("Retirement")));
    }

    /** After a crash, only the retirement itself has the time at which the player left. */
    @Test
    void retirementAfterACrashHasTheRightPlace() {
        final List<String> log = new ArrayList<>(LOG);
        log.remove("event=leave season=63 time=1300 player=Bredark");
        assertEquals("Bredark", deaths(log).getFirst().victim());
    }

    /** Somebody who left less than 5 minutes before the victory still counts as alive in the match. */
    @Test
    void leavingShortlyBeforeTheVictoryIsARetirement() {
        final List<String> log = new ArrayList<>(LOG);
        final int victory = log.indexOf("event=traitors season=63 time=2501 players=Snodog627");
        log.add(victory, "event=leave season=63 time=2400 player=Snodog627");
        assertTrue(deaths(log).contains(new Death("Snodog627", "Retirement", false)));
        log.add(victory + 3, "event=join season=63 time=2550 player=Snodog627 team=yellow");
        assertFalse(deaths(log).stream().anyMatch(death -> death.victim().equals("Snodog627")));
    }

    @Test
    void matchWithoutAVictoryHasRetirements() {
        final List<String> log = LOG.stream().filter(line -> !line.startsWith("event=victory")).toList();
        assertEquals(new Death("Bredark", "Retirement", false), deaths(log).getFirst());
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
        // One player has another name in the statistics
        final PreviousNames names = PreviousNames.read(new CommunityFiles(COMMUNITY), data);
        final SeasonResults results = SeasonReport.read(S51, names).toResults();
        assertEquals(data.seasons.get(season).players(), results.results().size());
        assertEquals(data.seasons.get(season).teamAmount(), results.results().stream().filter(SeasonResults.Result::won).count());
        for (SeasonResults.Result result : results.results()) {
            final StatPlayer player = data.players.stream()
                    .filter(other -> other.name.equals(result.name())).findFirst().orElseThrow();
            assertEquals(player.position[season], result.position(), result.name());
            assertEquals(player.kills[season], result.kills(), result.name());
            assertEquals(player.winner[season] == 1, result.won(), result.name());
        }
    }

    @Test
    void theDeathsOfS62GiveTheResultsOfS62() throws IOException {
        final SeasonResults expected = SeasonResults.read(Path.of("src", "test", "resources", "S62.txt"), PreviousNames.NONE);
        final SeasonResults actual = SeasonReport.read(S62, PreviousNames.NONE).toResults();
        assertEquals(new HashSet<>(expected.results()), new HashSet<>(actual.results()));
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

        // Traitors of different teams are on the same side
        report.traitors.add("YeetFrog");
        report.deaths.add(new Death("Snodog627", "YeetFrog", false));
        assertTrue(report.isTeamKill(report.deaths.getLast()));
        assertEquals(1, report.kills("YeetFrog", true));
    }

    @Test
    void readsItsOwnFileAndRefusesMistakes() throws IOException {
        final Path file = folder.resolve("S63.txt");
        final List<String> lines = report().toLines(Map.of("YeetFrog", "Check this"));
        Files.write(file, lines);
        assertEquals(lines, SeasonReport.read(file, PreviousNames.NONE).toLines(Map.of("YeetFrog", "Check this")));

        final String text = String.join("\n", lines);
        for (String wrong : List.of(text.replace("death:Vogelfan", "death:Vogelfn"), text.replace("death:Vogelfan", "death:YeetFrog"),
                text.replace("last_alive,Yellow", "last_alive,Yelow"), text.replace("traitor:", "traitr:"), text.replace("season:S63", "season:63"))) {
            Files.writeString(file, wrong);
            assertThrows(IOException.class, () -> SeasonReport.read(file, PreviousNames.NONE), wrong);
        }
    }

    // ---- Files ----

    /** Removes S62 from the posts, and adds it again from the report. */
    @Test
    void writesTheSamePostsAsTheCommunity() throws IOException {
        final String part1 = readText("Reddit/stats-1.md");
        final String part2 = readText("Reddit/stats-2.md");
        final StatsPost post = new StatsPost(withoutS62(part1), withoutS62(part2));
        assertEquals("61", post.lastSeason());
        post.add(SeasonReport.read(S62, PreviousNames.NONE));
        assertEquals("62", post.lastSeason());
        assertSameLines(part1, post.firstPart());
        assertSameLines(part2, post.secondPart());
    }

    private static String readText(String file) throws IOException {
        return Files.readString(COMMUNITY.resolve(file)).replace("\r\n", "\n");
    }

    private static String withoutS62(String text) {
        final Pattern list = Pattern.compile("\\*\\*(\\d+\\w\\w-)?(.+?)(?: \\((\\d+)\\))?:\\*\\* (.*)");
        final List<String> result = new ArrayList<>();
        for (String line : text.split("\n\n")) {
            if (line.startsWith("**Season 62:")) continue;
            final Matcher matcher = list.matcher(line);
            if (line.startsWith("**Season") || !matcher.matches() || !line.contains("S62")) {
                result.add(line);
                continue;
            }
            final List<String> items = Stream.of(matcher.group(4).split(", ")).filter(item -> !item.contains("S62")).toList();
            if (items.isEmpty()) continue;
            final int removed = matcher.group(4).split(", ").length - items.size();
            final String count = matcher.group(3) == null ? "" : " (" + (Integer.parseInt(matcher.group(3)) - removed) + ")";
            result.add("**" + (matcher.group(1) == null ? "" : matcher.group(1)) + matcher.group(2) + count + ":** " + String.join(", ", items));
        }
        return String.join("\n\n", result);
    }

    /** The order of players with the same number of wins or kills is not important. */
    private static void assertSameLines(String expected, String actual) {
        assertEquals(Stream.of(expected.split("\n\n")).sorted().toList(), Stream.of(actual.split("\n\n")).sorted().toList());
    }

    @Test
    void writesTheSameRankingsAsTheCommunity() throws IOException {
        final StatData data = ToolsTest.untilS61();
        SeasonReport.read(S62, PreviousNames.NONE).toResults().addTo(data);
        final List<String> expected = Stream.of(readText("Reddit/rankings.md").split("\n\n")).map(String::strip).toList();
        final List<String> actual = Stream.of(RedditText.post(data).split("\n\n")).map(String::strip).toList();
        // The last line has the players without a rank. The post has some players who left after the same season in another order
        assertEquals(expected.subList(0, expected.size() - 1), actual.subList(0, actual.size() - 1));
        assertEquals(sortedNames(expected.getLast()), sortedNames(actual.getLast()));
    }

    private static List<String> sortedNames(String line) {
        return Stream.of(line.replace("**", "").replace("No longer classified: ", "").split(", ")).sorted().toList();
    }

    /** A cell too many or too few breaks a table. */
    @Test
    void pagesHaveCompleteTables() throws IOException {
        final StatsPost post = new RedditFiles(COMMUNITY).readStats();
        final Map<Path, String> pages = StatsPages.write(COMMUNITY, post, StatData.load(COMMUNITY.resolve("Statistics/DataS62.txt")));
        assertEquals(6, pages.size());
        pages.forEach((page, text) -> {
            final List<String> rows = text.lines().filter(line -> line.startsWith("|")).toList();
            assertTrue(rows.size() > 5, page.toString());
            final long cells = rows.getFirst().chars().filter(character -> character == '|').count();
            for (String row : rows) assertEquals(cells, row.chars().filter(character -> character == '|').count(), row);
        });
    }

    @Test
    void postsFitOnReddit() throws IOException {
        for (String file : List.of("stats-1.md", "stats-2.md", "rankings.md")) {
            assertTrue(readText("Reddit/" + file).length() <= RedditFiles.MAXIMUM_LENGTH, file);
        }
        assertEquals("3 of 40000 characters", RedditFiles.describeLength("a\r\nb"));
        assertTrue(RedditFiles.describeLength("a".repeat(40_001)).contains("TOO LONG"));
    }

    @Test
    void updatesAllFiles() throws IOException {
        final SeasonUpdate update = new SeasonUpdate(folder, StatData.load(folder.resolve("Statistics/DataS62.txt")), report());
        assertEquals(Files.readString(COMMUNITY.resolve("players.txt")), Files.readString(folder.resolve("players.txt")), "Nothing changes before saving");
        assertEquals(List.of(), update.warnings());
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

        final String stats = Files.readString(folder.resolve("Reddit/stats-1.md")) + Files.readString(folder.resolve("Reddit/stats-2.md"));
        assertTrue(stats.contains("\n**Season 63:** **Newcomer**\r\n"));
        assertTrue(stats.contains("S62: Vogelfan, S63: Snodog627's Wolf\r\n"));
        assertFalse(stats.replace("\r\n", "").contains("\n"));
        final String rankings = Files.readString(folder.resolve("Reddit/rankings.md"));
        assertTrue(rankings.startsWith("*Note: Results from Season 1-") && rankings.contains("Newcomer") && rankings.contains("**No longer classified: "));

        final Path pages = folder.resolve("Statistics/Markdown");
        assertTrue(Files.readString(pages.resolve("README.md")).contains("season 63"));
        assertTrue(Files.readString(pages.resolve("seasons.md")).contains("| 63 | 2026-05-30 | 5 | **Newcomer** |"));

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
