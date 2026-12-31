package uhc.data.files;

import uhc.arguments.block.BlockPos;
import uhc.game.CommunityMode;
import uhc.game.GameOptions;
import uhc.game.player.PlayerData;
import uhc.game.season.Season;
import uhc.resource.world.BiomeId;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Reads and writes the data files of a community, which are stored in {@code Files/<community>}.
 */
public final class CommunityFiles {

    private static final String PLAYER_CONNECTIONS = "playerConnections.txt";
    private static final String PLAYER_CONNECTIONS_COPY = "playerConnections_copy.txt";

    private final Path folder;

    public CommunityFiles(CommunityMode mode) {
        Objects.requireNonNull(mode, "Data Error: CommunityMode cannot be null.");
        this.folder = Path.of("Files", mode.getFolder());
    }

    /** @return the folder with all files of the community. */
    public Path getFolder() {
        return folder;
    }

    /** A location for a control point. */
    public record ControlPointLocation(BlockPos pos, BiomeId biome) {}

    /** The seasons in which two players were on the same team. */
    public record ConnectionLine(int player1, int player2, List<Double> seasons) {

        @Override
        public String toString() {
            return player1 + "," + player2 + ",[" + String.join(",", seasons.stream().map(ConnectionLine::format).toList()) + "]";
        }

        /** Writes whole seasons without decimals, for example 62 and 45.1. */
        private static String format(double season) {
            return season == Math.rint(season) ? String.valueOf((long) season) : String.valueOf(season);
        }
    }

    /** Turns the values of one line into an object. */
    @FunctionalInterface
    private interface LineParser<T> {
        T parse(String[] values);
    }

    public UhcData readUhcData() throws IOException {
        final String file = "uhc_data.txt";
        final List<String> lines = readLines(file);
        final int[] start = Arrays.stream(findValue(file, lines, "startCoordinate").split(","))
                .mapToInt(value -> Integer.parseInt(value.trim()))
                .toArray();

        int minTraitorRank = 0;
        int traitorWaitTime = 0;
        if (GameOptions.TRAITOR_FACTION) {
            minTraitorRank = Integer.parseInt(findValue(file, lines, "minTraitorRank"));
            traitorWaitTime = Integer.parseInt(findValue(file, lines, "traitorWaitTime"));
        }

        return new UhcData(
                findValue(file, lines, "uhcNumber"),
                findValue(file, lines, "communityName"),
                BlockPos.absolute(start),
                minTraitorRank,
                traitorWaitTime);
    }

    /** @return all known players, also those that do not participate. */
    public List<PlayerData> readPlayers() throws IOException {
        return readValues("players.txt", 5, values -> new PlayerData(
                Integer.parseInt(values[0]),
                values[1],
                Integer.parseInt(values[2]),
                Float.parseFloat(values[3]),
                Boolean.parseBoolean(values[4])));
    }

    public List<Season> readSeasons() throws IOException {
        return readValues("seasonData.txt", 5, values -> new Season(
                Double.parseDouble(values[0]),
                Integer.parseInt(values[1]),
                LocalDate.of(Integer.parseInt(values[2]), Integer.parseInt(values[3]), Integer.parseInt(values[4]))));
    }

    public List<ControlPointLocation> readControlPoints() throws IOException {
        return readValues("controlPoints.txt", 4, values -> new ControlPointLocation(
                BlockPos.absolute(Integer.parseInt(values[0]), Integer.parseInt(values[1]), Integer.parseInt(values[2])),
                BiomeId.valueOf(values[3].toUpperCase(Locale.ROOT))));
    }

    public List<String> readQuotes() throws IOException {
        return readLines("quotes.txt").stream()
                .map(quote -> quote.replace("\\n", "\n").replace("\\\"", "\""))
                .toList();
    }

    /** @return per team the IDs of the players that have to be on it. */
    public List<List<Integer>> readPreAssignedTeams() throws IOException {
        return readValues("preAssignedTeams.txt", 1, values -> Arrays.stream(values).map(Integer::parseInt).toList());
    }

    public List<ConnectionLine> readPlayerConnections() throws IOException {
        return readConnections(PLAYER_CONNECTIONS);
    }

    /**
     * Stores who played together.
     *
     * @param connections the connections to add, or to replace when the players already have a connection.
     * @param official    {@code true} to change the official file, {@code false} to write the result to a copy.
     */
    public void updatePlayerConnections(List<ConnectionLine> connections, boolean official) throws IOException {
        final List<ConnectionLine> result = readConnections(PLAYER_CONNECTIONS);
        for (ConnectionLine connection : connections) {
            boolean replaced = false;
            for (int i = 0; i < result.size(); i++) {
                final ConnectionLine existing = result.get(i);
                if (existing.player1() == connection.player1() && existing.player2() == connection.player2()) {
                    result.set(i, connection);
                    replaced = true;
                }
            }
            if (!replaced) {
                result.add(connection);
            }
        }
        final String fileName = official ? PLAYER_CONNECTIONS : PLAYER_CONNECTIONS_COPY;
        Files.write(folder.resolve(fileName), result.stream().map(ConnectionLine::toString).toList(), StandardCharsets.UTF_8);
        System.out.println("File \"" + fileName + "\" updated.");
    }

    private List<ConnectionLine> readConnections(String fileName) throws IOException {
        final List<ConnectionLine> connections = new ArrayList<>();
        for (String line : readLines(fileName)) {
            if (line.isBlank()) continue;
            try {
                final String[] parts = line.split("\\[");
                final String[] ids = parts[0].split(",");
                final List<Double> seasons = Arrays.stream(parts[1].replace("]", "").split(","))
                        .map(Double::parseDouble)
                        .toList();
                connections.add(new ConnectionLine(Integer.parseInt(ids[0].trim()), Integer.parseInt(ids[1].trim()), seasons));
            } catch (RuntimeException e) {
                throw new IOException("Data Error: \"" + line + "\" in " + folder.resolve(fileName) + " is not a valid connection.", e);
            }
        }
        return connections;
    }

    private String findValue(String fileName, List<String> lines, String key) throws IOException {
        for (String line : lines) {
            if (line.startsWith(key + ":")) {
                return line.substring(key.length() + 1).trim();
            }
        }
        throw new IOException("Data Error: \"" + key + "\" is missing in " + folder.resolve(fileName) + ".");
    }

    private <T> List<T> readValues(String fileName, int minimumValues, LineParser<T> parser) throws IOException {
        final List<T> result = new ArrayList<>();
        for (String line : readLines(fileName)) {
            if (line.isBlank()) continue;
            final String[] values = line.trim().split(",");
            if (values.length < minimumValues) {
                throw new IOException("Data Error: \"" + line + "\" in " + folder.resolve(fileName) + " has "
                        + values.length + " values, but " + minimumValues + " are needed.");
            }
            try {
                result.add(parser.parse(values));
            } catch (RuntimeException e) {
                throw new IOException("Data Error: \"" + line + "\" in " + folder.resolve(fileName) + " cannot be read. " + e.getMessage(), e);
            }
        }
        return result;
    }

    private List<String> readLines(String fileName) throws IOException {
        final Path file = folder.resolve(fileName);
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            throw new IOException("Data Error: The file " + file + " does not exist.", e);
        }
    }
}
