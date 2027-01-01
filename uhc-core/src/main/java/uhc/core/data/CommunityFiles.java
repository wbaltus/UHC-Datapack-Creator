package uhc.core.data;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Reads and writes the data files of the community. The formats are described in {@code Documentation/DATA_FILES.md}.
 */
public final class CommunityFiles {

    private static final String CONNECTIONS = "playerConnections.txt";
    private static final String CONNECTIONS_COPY = "playerConnections_copy.txt";
    private static final String TEAMS = "teams.txt";

    private final Path folder;

    public CommunityFiles(Path folder) {
        this.folder = folder;
    }

    public Path folder() {
        return folder;
    }

    public Settings readSettings() throws IOException {
        final String file = "uhc_data.txt";
        final List<String> lines = readLines(file);
        try {
            return new Settings(
                    find(file, lines, "uhcNumber"),
                    find(file, lines, "communityName"),
                    location(find(file, lines, "startCoordinate").split(",")),
                    Integer.parseInt(find(file, lines, "minTraitorRank")),
                    Integer.parseInt(find(file, lines, "traitorWaitTime")));
        } catch (RuntimeException e) {
            throw new IOException(folder.resolve(file) + " has a wrong value. " + e.getMessage(), e);
        }
    }

    /** @return all known players, also those that do not participate. */
    public List<PlayerData> readPlayers() throws IOException {
        return read("players.txt", 5, values -> new PlayerData(
                Integer.parseInt(values[0]),
                values[1],
                Integer.parseInt(values[2]),
                Double.parseDouble(values[3]),
                Boolean.parseBoolean(values[4])));
    }

    public List<Season> readSeasons() throws IOException {
        return read("seasonData.txt", 5, values -> new Season(
                Double.parseDouble(values[0]),
                Integer.parseInt(values[1]),
                LocalDate.of(Integer.parseInt(values[2]), Integer.parseInt(values[3]), Integer.parseInt(values[4]))));
    }

    /** @return the identifier of the player for each name that they had before. */
    public Map<String, Integer> readPreviousNames() throws IOException {
        final Map<String, Integer> names = new LinkedHashMap<>();
        for (String[] line : read("previousNames.txt", 2, values -> values)) {
            for (int i = 1; i < line.length; i++) {
                final String name = line[i].trim();
                try {
                    if (names.put(name, Integer.parseInt(line[0].trim())) != null) throw new IOException(name + " is in previousNames.txt more than once.");
                } catch (NumberFormatException e) {
                    throw wrongLine("previousNames.txt", String.join(",", line), e);
                }
            }
        }
        return names;
    }

    public List<ControlPointLocation> readControlPoints() throws IOException {
        return read("controlPoints.txt", 4, values ->
                new ControlPointLocation(location(values), values[3].trim().toLowerCase(Locale.ROOT)));
    }

    public List<String> readQuotes() throws IOException {
        return readLines("quotes.txt").stream()
                .filter(line -> !line.isBlank())
                .map(quote -> quote.replace("\\n", "\n").replace("\\\"", "\""))
                .toList();
    }

    /** @return per team the identifiers of the players that have to be on it. */
    public List<List<Integer>> readPreAssignedTeams() throws IOException {
        return read("preAssignedTeams.txt", 1, values -> Arrays.stream(values).map(Integer::parseInt).toList());
    }

    /** @return the names of the players on each generated team. */
    public List<List<String>> readTeams() throws IOException {
        return read(TEAMS, 1, values -> Arrays.stream(values).map(String::trim).toList());
    }

    /** Saves generated teams, so that the plugin can assign them. */
    public void writeTeams(List<List<String>> teams) throws IOException {
        Files.write(folder.resolve(TEAMS), teams.stream().map(team -> String.join(",", team)).toList(), StandardCharsets.UTF_8);
    }

    public List<Connection> readConnections() throws IOException {
        final List<Connection> result = new ArrayList<>();
        for (String line : readLines(CONNECTIONS)) {
            if (line.isBlank()) continue;
            try {
                final String[] parts = line.split("\\[");
                final String[] ids = parts[0].split(",");
                final List<Double> seasons = Arrays.stream(parts[1].replace("]", "").split(","))
                        .map(Double::parseDouble)
                        .toList();
                result.add(new Connection(Integer.parseInt(ids[0].trim()), Integer.parseInt(ids[1].trim()), seasons));
            } catch (RuntimeException e) {
                throw wrongLine(CONNECTIONS, line, e);
            }
        }
        return result;
    }

    /**
     * Adds connections, or replaces those of players that already have one.
     *
     * @param official {@code true} to change the official file, {@code false} to write the result to a copy.
     */
    public void updateConnections(List<Connection> connections, boolean official) throws IOException {
        final List<Connection> result = new ArrayList<>(readConnections());
        for (Connection connection : connections) {
            boolean replaced = false;
            for (int i = 0; i < result.size(); i++) {
                final Connection existing = result.get(i);
                if (existing.player1() == connection.player1() && existing.player2() == connection.player2()) {
                    result.set(i, connection);
                    replaced = true;
                }
            }
            if (!replaced) {
                result.add(connection);
            }
        }
        Files.write(folder.resolve(official ? CONNECTIONS : CONNECTIONS_COPY),
                result.stream().map(Connection::format).toList(), StandardCharsets.UTF_8);
    }

    private static Location location(String[] values) {
        return new Location(Integer.parseInt(values[0].trim()), Integer.parseInt(values[1].trim()), Integer.parseInt(values[2].trim()));
    }

    private String find(String file, List<String> lines, String key) throws IOException {
        for (String line : lines) {
            if (line.startsWith(key + ":")) {
                return line.substring(key.length() + 1).trim();
            }
        }
        throw new IOException("\"" + key + "\" is missing in " + folder.resolve(file) + ".");
    }

    private <T> List<T> read(String file, int minimumValues, Function<String[], T> parser) throws IOException {
        final List<T> result = new ArrayList<>();
        for (String line : readLines(file)) {
            if (line.isBlank()) continue;
            final String[] values = line.trim().split(",");
            if (values.length < minimumValues) {
                throw new IOException("\"" + line + "\" in " + folder.resolve(file) + " has " + values.length
                        + " values, but " + minimumValues + " are needed.");
            }
            try {
                result.add(parser.apply(values));
            } catch (RuntimeException e) {
                throw wrongLine(file, line, e);
            }
        }
        return result;
    }

    private IOException wrongLine(String file, String line, RuntimeException cause) {
        return new IOException("\"" + line + "\" in " + folder.resolve(file) + " cannot be read. " + cause.getMessage(), cause);
    }

    private List<String> readLines(String file) throws IOException {
        final Path path = folder.resolve(file);
        try {
            return Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            throw new IOException("The file " + path + " does not exist.", e);
        }
    }
}
