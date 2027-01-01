package uhc.tools;

import uhc.core.data.CommunityFiles;
import uhc.core.data.Connection;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/** Calculates all statistics again from the files in Seasons, which are leading. Use it after a correction in one of them. */
public final class StatsUpdate {

    private final FileChanges changes = new FileChanges();
    private final StatData data;

    public StatsUpdate(Path folder) throws IOException {
        final CommunityFiles files = new CommunityFiles(folder);
        final Path statistics = StatData.latest(folder.resolve("Statistics"));
        final StatData old = StatData.load(statistics);
        final List<SeasonReport> reports = readReports(folder, old);
        data = calculate(old, reports);
        changes.put(statistics, String.join("\n", data.lines()) + "\n");

        final List<String> players = new ArrayList<>(List.of(FileChanges.read(folder.resolve("players.txt")).split("\n")));
        players.replaceAll(line -> SeasonUpdate.withRank(line, data));
        changes.put(folder.resolve("players.txt"), String.join("\n", players));
        changes.put(folder.resolve("seasonData.txt"), String.join("\n", reports.stream().map(report -> SeasonUpdate.seasonLine(report)).toList()));
        changes.put(folder.resolve("playerConnections.txt"), String.join("\n", connections(files, reports)));

        final RedditFiles reddit = new RedditFiles(folder);
        final StatsPost post = reddit.readStats();
        post.replaceSeasons(reports);
        changes.putAll(reddit.write(post, data));
        changes.putAll(StatsPages.write(folder, post, data));
    }

    /** @return the files of all seasons in the statistics, in the same order. */
    static List<SeasonReport> readReports(Path folder, StatData data) throws IOException {
        final PreviousNames names = PreviousNames.read(new CommunityFiles(folder), data);
        final List<SeasonReport> reports = new ArrayList<>();
        for (StatSeason season : data.seasons) {
            final Path file = folder.resolve("Seasons").resolve(season.name() + ".txt");
            if (!Files.exists(file)) throw new IOException(file + " does not exist, so the statistics cannot be calculated.");
            final SeasonReport report = SeasonReport.read(file, names);
            if (!report.season.equals(season.name())) throw new IOException(file + " is about " + report.season + ".");
            reports.add(report);
        }
        return reports;
    }

    /** @param old has the players, because their identifiers never change. Its results are not used. */
    static StatData calculate(StatData old, List<SeasonReport> reports) {
        final StatData data = new StatData();
        for (StatPlayer player : old.players) data.players.add(new StatPlayer(player.name, 0));
        for (SeasonReport report : reports) {
            final SeasonResults results = report.toResults();
            new SeasonResults(results.season(), results.date(), List.of(), results.results(), results.rules()).addTo(data);
        }
        for (int i = 0; i < data.players.size(); i++) data.players.get(i).active = old.players.get(i).active;
        return data;
    }

    private List<String> connections(CommunityFiles files, List<SeasonReport> reports) throws IOException {
        final Map<List<Integer>, TreeSet<Double>> seasons = new TreeMap<>(Comparator.comparing((List<Integer> pair) -> pair.get(0))
                .thenComparing(pair -> pair.get(1)));
        // The team generator can have added the coming season already
        final double last = reports.getLast().number();
        for (Connection connection : files.readConnections()) {
            for (double season : connection.seasons()) {
                if (season > last) add(seasons, connection.player1(), connection.player2(), season);
            }
        }
        final List<String> names = data.players.stream().map(player -> player.name).toList();
        for (SeasonReport report : reports) {
            for (List<String> team : report.teams.values()) {
                final List<Integer> ids = team.stream().map(name -> names.indexOf(name) + 1).sorted().toList();
                for (int i = 0; i < ids.size(); i++) {
                    for (int j = i + 1; j < ids.size(); j++) add(seasons, ids.get(i), ids.get(j), report.number());
                }
            }
        }
        return seasons.entrySet().stream()
                .map(pair -> new Connection(pair.getKey().get(0), pair.getKey().get(1), List.copyOf(pair.getValue())).format()).toList();
    }

    private static void add(Map<List<Integer>, TreeSet<Double>> seasons, int player1, int player2, double season) {
        seasons.computeIfAbsent(List.of(player1, player2), pair -> new TreeSet<>()).add(season);
    }

    public List<Path> changedFiles() throws IOException {
        return changes.changedFiles();
    }

    public void save() throws IOException {
        changes.save();
    }
}
