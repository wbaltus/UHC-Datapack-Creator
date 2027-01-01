package uhc.tools;

import uhc.core.data.CommunityFiles;
import uhc.core.data.Connection;
import uhc.core.data.PlayerData;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Adds a season to all files of the community. Everything is calculated first, so that a mistake never leaves half of the changes. */
public final class SeasonUpdate {

    private final Map<Path, String> contents = new LinkedHashMap<>();
    private final List<Path> redditFiles;
    private final List<String> warnings = new ArrayList<>();

    /** @param data the statistics up to the previous season. The new season is added to it. */
    public SeasonUpdate(Path folder, StatData data, SeasonReport report) throws IOException {
        final CommunityFiles files = new CommunityFiles(folder);
        final Path statistics = folder.resolve("Statistics").resolve("Data" + report.season + ".txt");
        if (Files.exists(statistics)) throw new IOException(statistics + " already exists, so this season was added before.");
        final double season = Double.parseDouble(report.season.substring(1));
        if (files.readSeasons().stream().anyMatch(existing -> existing.id() == season)) {
            throw new IOException("seasonData.txt already contains season " + report.season.substring(1) + ".");
        }

        final int known = data.players.size();
        report.toResults().addTo(data);
        contents.put(statistics, String.join("\n", data.lines()) + "\n");
        put(folder.resolve("players.txt"), players(files, data, report, known));
        put(folder.resolve("seasonData.txt"), read(folder.resolve("seasonData.txt")).stripTrailing() + "\n" + report.season.substring(1) + ","
                + report.players().size() + "," + report.date.format(DateTimeFormatter.ofPattern("yyyy,MM,dd")));
        put(folder.resolve("playerConnections.txt"), connections(files, data, report, season));

        final RedditFiles reddit = new RedditFiles(folder);
        final StatsPost post = reddit.readStats();
        warnAboutGaps(post, data, report);
        post.add(report);
        if (!report.rules.format().isEmpty()) {
            warnings.add("This season has the rule(s) " + String.join(", ", report.rules.format())
                    + ". Add a note to the winners in stats-1.md that explains why, and use the command pages.");
        }
        for (Map.Entry<Path, String> file : reddit.write(post, data).entrySet()) {
            put(file.getKey(), file.getValue());
            if (file.getValue().length() > RedditFiles.MAXIMUM_LENGTH) {
                warnings.add(file.getKey() + " has " + RedditFiles.describeLength(file.getValue()) + ".");
            }
        }
        redditFiles = List.copyOf(reddit.write(post, data).keySet());
        for (Map.Entry<Path, String> page : StatsPages.write(folder, post, data).entrySet()) {
            put(page.getKey(), page.getValue());
        }
    }

    /** Changes the ranks and the traitors, and adds new players. Everything else in the file stays the same. */
    private static String players(CommunityFiles files, StatData data, SeasonReport report, int known) throws IOException {
        final String season = report.season.substring(1);
        final List<PlayerData> players = files.readPlayers();
        final List<String> lines = new ArrayList<>(List.of(read(files.folder().resolve("players.txt")).stripTrailing().split("\n")));
        for (int id = known + 1; id <= data.players.size(); id++) {
            final String name = data.player(id).name;
            final int expected = id;
            final boolean exists = players.stream().anyMatch(player -> player.id() == expected && player.name().equals(name));
            if (!exists && players.stream().anyMatch(player -> player.id() == expected || player.name().equals(name))) {
                throw new IllegalArgumentException(name + " is new and gets identifier " + id + " in the statistics, but players.txt is different. "
                        + "If they are not new, use the name that they have in the statistics. Otherwise, correct players.txt.");
            }
            if (!exists) lines.add(id + "," + name + ",0,0,true");
        }
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            final String[] values = lines.get(i).split(",");
            final int id = Integer.parseInt(values[0].trim());
            if (id < 1 || id > data.players.size()) continue;
            final StatPlayer player = data.player(id);
            if (!Double.isNaN(player.rank)) values[2] = String.valueOf(Math.round(player.rank));
            if (report.traitors.contains(player.name)) values[3] = season;
            lines.set(i, String.join(",", values));
        }
        return String.join("\n", lines);
    }

    private static String connections(CommunityFiles files, StatData data, SeasonReport report, double season) throws IOException {
        final List<Connection> connections = new ArrayList<>(files.readConnections());
        final List<String> names = data.players.stream().map(player -> player.name).toList();
        for (List<String> team : report.teams.values()) {
            final List<Integer> ids = team.stream().map(name -> names.indexOf(name) + 1).sorted().toList();
            for (int i = 0; i < ids.size(); i++) {
                for (int j = i + 1; j < ids.size(); j++) {
                    connect(connections, ids.get(i), ids.get(j), season);
                }
            }
        }
        return String.join("\n", connections.stream().map(Connection::format).toList());
    }

    /** The team generator can have added the season already. */
    private static void connect(List<Connection> connections, int player1, int player2, double season) {
        for (int i = 0; i < connections.size(); i++) {
            final Connection connection = connections.get(i);
            if (connection.player1() == player1 && connection.player2() == player2) {
                final TreeSet<Double> seasons = new TreeSet<>(connection.seasons());
                if (seasons.add(season)) connections.set(i, new Connection(player1, player2, List.copyOf(seasons)));
                return;
            }
        }
        connections.add(new Connection(player1, player2, List.of(season)));
    }

    private void warnAboutGaps(StatsPost post, StatData data, SeasonReport report) {
        final String previous = data.seasons.get(data.seasons.size() - 2).name().substring(1);
        if (!post.lastSeason().equals(previous)) {
            warnings.add("The statistics for Reddit end at season " + post.lastSeason() + ", but the previous season was " + previous
                    + ". The seasons between them are missing, so the numbers of wins and kills will be too low.");
        }
        final List<String> unknown = report.players().stream()
                .filter(player -> !report.newPlayers.contains(player) && !post.knows(player)).toList();
        if (!unknown.isEmpty()) {
            warnings.add("The statistics for Reddit do not know " + String.join(", ", unknown)
                    + ". If they had another name before, change it in stats-1.md and stats-2.md first. Otherwise, they are listed twice.");
        }
    }

    /** Things that somebody should know before saving. */
    public List<String> warnings() {
        return warnings;
    }

    public List<Path> files() {
        return List.copyOf(contents.keySet());
    }

    /** @return the texts that have to be copied to Reddit. */
    public List<Path> redditFiles() {
        return redditFiles;
    }

    public void save() throws IOException {
        for (Map.Entry<Path, String> file : contents.entrySet()) {
            Files.createDirectories(file.getKey().getParent());
            Files.writeString(file.getKey(), file.getValue());
        }
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file).replace("\r\n", "\n");
    }

    /** Keeps the line endings of the file, so that git only shows the real changes. */
    private void put(Path file, String content) throws IOException {
        final boolean windows = Files.exists(file) && Files.readString(file).contains("\r\n");
        contents.put(file, windows ? content.replace("\n", "\r\n") : content);
    }
}
