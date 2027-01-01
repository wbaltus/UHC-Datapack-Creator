package uhc.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * All statistics after a season. Replaces the .mat files with the Players, Seasons and PlayerConnectivity variables.
 * Player indices are 1-based and equal the identifiers in players.txt.
 */
public class StatData {

    public static final Path COMMUNITY_FOLDER = Path.of("Files", "DIORITE");
    public static final Path DATA_FOLDER = COMMUNITY_FOLDER.resolve("Statistics");
    /** Generated files, not tracked by git. */
    public static final Path OUTPUT_FOLDER = DATA_FOLDER.resolve("Output");
    private static final Pattern SEASON_FILE = Pattern.compile("DataS(\\d+(?:\\.\\d+)?)\\.txt");

    public final List<StatSeason> seasons = new ArrayList<>();
    public final List<StatPlayer> players = new ArrayList<>();
    /** Rows of {player 1, player 2, times played together}, sorted, with player 1 < player 2. */
    public final List<int[]> connections = new ArrayList<>();

    public StatPlayer player(int index) {
        return players.get(index - 1);
    }

    /** Records that two players were in a team together once more. */
    public void addConnection(int playerA, int playerB) {
        int player1 = Math.min(playerA, playerB);
        int player2 = Math.max(playerA, playerB);
        int row = 0;
        for (int[] connection : connections) {
            if (connection[0] == player1 && connection[1] == player2) {
                connection[2]++;
                return;
            }
            if (connection[0] < player1 || connection[0] == player1 && connection[1] < player2) row++;
        }
        connections.add(row, new int[]{player1, player2, 1});
    }

    /** Loads the data with a name such as DataS61. */
    public static StatData load(String name) throws IOException {
        return load(DATA_FOLDER.resolve(name + ".txt"));
    }

    /** Loads the file with the highest season number. */
    public static StatData loadLatest() throws IOException {
        return load(latest(DATA_FOLDER));
    }

    static Path latest(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(file -> seasonOf(file) >= 0).max(Comparator.comparingDouble(StatData::seasonOf))
                    .orElseThrow(() -> new IOException("There is no file such as DataS62.txt in " + folder + "."));
        }
    }

    private static double seasonOf(Path file) {
        Matcher matcher = SEASON_FILE.matcher(file.getFileName().toString());
        return matcher.matches() ? Double.parseDouble(matcher.group(1)) : -1;
    }

    public static StatData load(Path file) throws IOException {
        StatData data = new StatData();
        String section = "";
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank() || line.startsWith("//")) continue;
            if (line.startsWith("[")) {
                section = line;
                continue;
            }
            String[] split = line.split(",");
            switch (section) {
                case "[seasons]" -> data.seasons.add(new StatSeason(split[0], Integer.parseInt(split[1]),
                        LocalDate.parse(split[2]), Integer.parseInt(split[3]), readRules(split, file)));
                case "[players]" -> data.readPlayerLine(split);
                case "[connections]" -> data.connections.add(Arrays.stream(split).mapToInt(Integer::parseInt).toArray());
                default -> throw new IOException("Unexpected line in " + file + ": " + line);
            }
        }
        // A wrong name would undo the disqualification without a message
        for (StatSeason season : data.seasons) {
            for (String name : season.rules().disqualified()) {
                if (data.players.stream().noneMatch(player -> player.name.equals(name))) {
                    throw new IOException(name + " is disqualified in " + season.name() + ", but is not a player in " + file + ".");
                }
            }
        }
        return data;
    }

    private static SeasonRules readRules(String[] split, Path file) throws IOException {
        try {
            return SeasonRules.parse(Arrays.asList(split).subList(4, split.length));
        } catch (IllegalArgumentException e) {
            throw new IOException(split[0] + " in " + file + " cannot be read. " + e.getMessage(), e);
        }
    }

    private void readPlayerLine(String[] split) throws IOException {
        if (split[0].equals("player")) {
            StatPlayer player = new StatPlayer(split[2], seasons.size());
            player.active = split[3].equals("1");
            player.rank = Double.parseDouble(split[4]);
            player.survivalRate = Double.parseDouble(split[5]);
            players.add(player);
            return;
        }
        StatPlayer player = players.get(players.size() - 1);
        double[] values = Arrays.stream(split).skip(1).mapToDouble(Double::parseDouble).toArray();
        if (values.length != seasons.size()) {
            throw new IOException(player.name + " has " + values.length + " values for " + split[0] + " instead of " + seasons.size());
        }
        switch (split[0]) {
            case "participation" -> player.participation = values;
            case "kills" -> player.kills = values;
            case "position" -> player.position = values;
            case "winner" -> player.winner = values;
            case "rankHistory" -> player.rankHistory = values;
            case "rankPosition" -> player.rankPosition = values;
            case "performanceScore" -> player.performanceScore = values;
            default -> throw new IOException("Unknown player data: " + split[0]);
        }
    }

    public void save(String name) throws IOException {
        save(DATA_FOLDER.resolve(name + ".txt"));
    }

    public void save(Path file) throws IOException {
        writeLines(file, lines(), "\n");
    }

    List<String> lines() {
        List<String> lines = new ArrayList<>();
        lines.add("// Format: name, number of players, date, members in winning team, rules if there are any");
        lines.add("[seasons]");
        for (StatSeason season : seasons) {
            lines.add(season.name() + "," + season.players() + "," + season.date() + "," + season.teamAmount()
                    + season.rules().format().stream().map(rule -> "," + rule).collect(Collectors.joining()));
        }
        lines.add("// Format: player, identifier, name, active, rank, survival rate. Followed by one value per season");
        lines.add("[players]");
        for (int i = 1; i <= players.size(); i++) {
            StatPlayer player = player(i);
            lines.add("player," + i + "," + player.name + "," + (player.active ? 1 : 0) + "," + number(player.rank) + "," + number(player.survivalRate));
            lines.add(row("participation", player.participation));
            lines.add(row("kills", player.kills));
            lines.add(row("position", player.position));
            lines.add(row("winner", player.winner));
            lines.add(row("rankHistory", player.rankHistory));
            lines.add(row("rankPosition", player.rankPosition));
            lines.add(row("performanceScore", player.performanceScore));
        }
        lines.add("// Format: player 1, player 2, times played together");
        lines.add("[connections]");
        for (int[] connection : connections) {
            lines.add(connection[0] + "," + connection[1] + "," + connection[2]);
        }
        return lines;
    }

    private static String row(String name, double[] values) {
        StringBuilder line = new StringBuilder(name);
        for (double value : values) line.append(',').append(number(value));
        return line.toString();
    }

    private static String number(double value) {
        return value == Math.rint(value) && Math.abs(value) < 1e9 ? Long.toString((long) value) : Double.toString(value);
    }

    /** Writes the lines, each followed by the given ending, and creates missing folders. */
    static void writeLines(Path file, List<String> lines, String ending) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        StringBuilder content = new StringBuilder();
        for (String line : lines) content.append(line).append(ending);
        Files.writeString(file, content);
    }

    static void writeOutput(String fileName, List<String> lines, String ending) throws IOException {
        Path file = OUTPUT_FOLDER.resolve(fileName);
        writeLines(file, lines, ending);
        System.out.println("Saved " + file);
    }
}
