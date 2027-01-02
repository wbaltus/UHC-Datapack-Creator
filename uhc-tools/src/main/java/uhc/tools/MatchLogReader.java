package uhc.tools;

import uhc.core.data.LogEvent;
import uhc.core.data.PlayerData;
import uhc.core.rules.Team;
import uhc.tools.SeasonReport.Death;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

/** Makes the report of a season from the server log. */
public final class MatchLogReader {

    private static final Pattern OLD_LOG = Pattern.compile("(\\d{4}-\\d{2}-\\d{2})-(\\d+)\\.log\\.gz");

    /** The names on Reddit. Other causes are written in the same way as in Minecraft. */
    private static final Map<String, String> CAUSES = Map.ofEntries(
            Map.entry("fall", "Gravity"), Map.entry("fly_into_wall", "Gravity"), Map.entry("stalagmite", "Gravity"),
            Map.entry("drown", "Water"), Map.entry("freeze", "Frost"), Map.entry("outside_border", "World Border"),
            Map.entry("in_fire", "Fire"), Map.entry("on_fire", "Fire"), Map.entry("hot_floor", "Magma"),
            Map.entry("in_wall", "Suffocation"), Map.entry("starve", "Hunger"), Map.entry("out_of_world", "Void"),
            Map.entry("tnt", "TNT"), Map.entry("tnt_minecart", "TNT"), Map.entry("wither_skeleton", "Wither Skeleton"),
            Map.entry("generic_kill", SeasonReport.RETIREMENT));

    /**
     * A match in the log.
     *
     * @param notes comments per victim, for deaths that somebody has to check.
     */
    public record Match(SeasonReport report, boolean test, boolean decided, Map<String, String> notes) {}

    private MatchLogReader() {}

    /** Reads all matches in a folder with logs, from old to new. A match can continue in the next log after a restart. */
    public static List<Match> read(Path folder) throws IOException {
        final List<Path> files = new ArrayList<>();
        try (Stream<Path> all = Files.list(folder)) {
            all.filter(file -> OLD_LOG.matcher(file.getFileName().toString()).matches())
                    .sorted(Comparator.comparing(MatchLogReader::day).thenComparingInt(MatchLogReader::number)).forEach(files::add);
        }
        final Path latest = folder.resolve("latest.log");
        if (Files.exists(latest)) files.add(latest);
        if (files.isEmpty()) throw new IOException("There are no server logs in " + folder.toAbsolutePath() + ".");

        final List<LogEvent> events = new ArrayList<>();
        for (Path file : files) {
            try (BufferedReader reader = open(file)) {
                reader.lines().map(LogEvent::parse).flatMap(Optional::stream).forEach(events::add);
            }
        }
        return matches(events);
    }

    /** @param season a season such as S62, or {@code null} for the last one. @return its last match with a victory, or else its last match. */
    static Match choose(List<Match> matches, String season) {
        final List<Match> real = matches.stream().filter(match -> !match.test() && (season == null || match.report().season.equals(season))).toList();
        if (real.isEmpty()) {
            throw new IllegalArgumentException("There is no match" + (season == null ? "" : " of " + season) + " in the logs. Matches found: "
                    + matches.stream().map(match -> match.report().season + " on " + match.report().date + (match.test() ? " (test with bots)" : ""))
                    .toList() + ". Matches on a server with online-mode=false are tests.");
        }
        return real.stream().filter(Match::decided).reduce((first, second) -> second).orElse(real.getLast());
    }

    /** Players get their identifiers in the order of players.txt. Players who are not in that file come last. */
    static void findNewPlayers(SeasonReport report, StatData data, List<PlayerData> players) {
        final List<String> known = data.players.stream().map(player -> player.name).toList();
        final List<String> order = players.stream().sorted(Comparator.comparingInt(PlayerData::id)).map(PlayerData::name).toList();
        report.players().stream().filter(player -> !known.contains(player))
                .sorted(Comparator.comparingInt(player -> order.contains(player) ? order.indexOf(player) : Integer.MAX_VALUE))
                .forEach(report.newPlayers::add);
    }

    private static BufferedReader open(Path file) throws IOException {
        final InputStream input = Files.newInputStream(file);
        // Lines of other plugins can have characters that are not UTF-8. This reader replaces them
        return new BufferedReader(new InputStreamReader(file.toString().endsWith(".gz") ? new GZIPInputStream(input) : input, StandardCharsets.UTF_8));
    }

    private static String day(Path file) {
        return match(file).group(1);
    }

    private static int number(Path file) {
        return Integer.parseInt(match(file).group(2));
    }

    private static Matcher match(Path file) {
        final Matcher matcher = OLD_LOG.matcher(file.getFileName().toString());
        if (!matcher.matches()) throw new IllegalArgumentException(file + " is not a server log.");
        return matcher;
    }

    static List<Match> matches(List<LogEvent> events) {
        final List<Match> matches = new ArrayList<>();
        List<LogEvent> current = null;
        for (LogEvent event : events) {
            if (event.name().equals("start")) {
                if (current != null) matches.add(match(current));
                current = new ArrayList<>();
            }
            // Without a start, the log is not complete
            if (current == null) continue;
            current.add(event);
            if (event.name().equals("stop")) {
                matches.add(match(current));
                current = null;
            }
        }
        if (current != null) matches.add(match(current));
        return matches;
    }

    private static Match match(List<LogEvent> events) {
        final LogEvent start = events.getFirst();
        final SeasonReport report = new SeasonReport();
        report.season = "S" + start.get("season");
        report.date = LocalDate.parse(start.get("date"));
        final Map<String, String> notes = new LinkedHashMap<>();
        // Players who are away, and the number of deaths before they left
        final Map<String, Integer> away = new LinkedHashMap<>();
        // The time of each death in the report
        final List<Integer> times = new ArrayList<>();
        // The players of whom the plugin logged the retirement. They cannot continue when they join again
        final Set<String> retired = new HashSet<>();
        final List<String> known = new ArrayList<>();
        List<String> alive = List.of();
        boolean decided = false;

        for (LogEvent event : events) {
            final String player = event.get("player");
            switch (event.name()) {
                case "join" -> {
                    if (!retired.contains(player) && (!decided || alive.contains(player))) away.remove(player);
                    if (!known.contains(player) && !decided) {
                        known.add(player);
                        report.teams.computeIfAbsent(teamName(event.get("team")), team -> new ArrayList<>()).add(player);
                    }
                }
                case "leave" -> {
                    // After the victory, leaving is not a retirement
                    if (!decided) away.put(player, report.deaths.size());
                }
                case "retirement" -> {
                    // After a crash, there is no line for leaving. This line comes later, but has the time at which they left
                    final int left = Integer.parseInt(event.get("time"));
                    away.putIfAbsent(player, (int) times.stream().filter(time -> time <= left).count());
                    retired.add(player);
                }
                case "death" -> {
                    if (event.get("final").equals("true") && known.contains(player)) {
                        away.remove(player);
                        addDeath(report, notes, event, decided);
                        times.add(Integer.parseInt(event.get("time")));
                    }
                }
                case "traitors" -> event.list("players").stream().filter(known::contains).forEach(report.traitors::add);
                case "iron_man" -> {
                    if (known.contains(player)) report.ironMen.add(player);
                }
                case "victory" -> {
                    decided = true;
                    alive = event.list("alive");
                    report.captured = event.get("type").equals("control_point");
                    report.winner = event.get("winner").equals("traitors") ? SeasonReport.TRAITORS : teamName(event.get("winner"));
                    for (String other : known) {
                        if (!alive.contains(other) && report.isAlive(other)) away.putIfAbsent(other, report.deaths.size());
                    }
                }
                default -> { }
            }
        }
        if (!decided) away.keySet().retainAll(retired);
        away.keySet().retainAll(known);
        retire(report, notes, away, alive);
        return new Match(report, start.get("test").equals("true"), decided, notes);
    }

    private static void addDeath(SeasonReport report, Map<String, String> notes, LogEvent event, boolean decided) {
        final String killer = event.get("killer");
        final String source = event.get("cause");
        final String cause;
        if (killer.isEmpty()) {
            cause = causeName(source);
        } else {
            cause = source.equals("wolf") ? SeasonReport.possessive(killer) + " Wolf" : killer;
            if (!source.equals("player") && !source.equals("wolf")) {
                notes.put(event.get("player"), "Check this: Minecraft gave the kill to " + killer + ", but the cause was " + causeName(source) + ".");
            }
        }
        report.deaths.add(new Death(event.get("player"), cause, decided));
    }

    /**
     * Players who left and did not come back get a place between the deaths, at the moment that they left.
     *
     * @param alive the living players at the victory. They include players who left less than 5 minutes before it.
     */
    private static void retire(SeasonReport report, Map<String, String> notes, Map<String, Integer> away, List<String> alive) {
        int added = 0;
        for (Map.Entry<String, Integer> player : away.entrySet().stream().sorted(Map.Entry.comparingByValue()).toList()) {
            final String name = player.getKey();
            if (!report.isAlive(name)) continue;
            report.deaths.add(player.getValue() + added, new Death(name, SeasonReport.RETIREMENT, false));
            notes.put(name, "Check this: " + name + " left " + (alive.contains(name) ? "shortly before the victory " : "") + "and did not come back.");
            added++;
        }
    }

    private static String teamName(String key) {
        return Team.valueOf(key.toUpperCase(Locale.ROOT)).title();
    }

    private static String causeName(String source) {
        final String name = source.replace('_', ' ');
        return CAUSES.getOrDefault(source, name.isEmpty() ? "Unknown" : Character.toUpperCase(name.charAt(0)) + name.substring(1));
    }
}
