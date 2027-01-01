package uhc.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * The results of one season, from a text file.
 *
 * @param newPlayers players that are not in the statistics yet. They get the next identifiers, in this order.
 * @param rules      what is different about the results of this season
 */
public record SeasonResults(String season, LocalDate date, List<String> newPlayers, List<Result> results, SeasonRules rules) {

    /** The result of one player. Everybody on a team counts as playing together, also the traitors. */
    public record Result(String name, String team, int kills, int position, boolean won) {}

    public static SeasonResults read(Path file, PreviousNames names) throws IOException {
        String season = null;
        LocalDate date = null;
        SeasonRules rules = SeasonRules.NONE;
        List<String> newPlayers = new ArrayList<>();
        List<Result> results = new ArrayList<>();
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank() || line.startsWith("//")) continue;
            try {
                if (line.startsWith("season:")) {
                    season = line.substring("season:".length()).trim();
                } else if (line.startsWith("date:")) {
                    date = LocalDate.parse(line.substring("date:".length()).trim());
                } else if (line.startsWith("rule:")) {
                    rules = SeasonRules.parse(List.of(line.substring("rule:".length()).trim().split("\\s*,\\s*")));
                } else if (line.startsWith("new:")) {
                    newPlayers.add(line.substring("new:".length()).trim());
                } else {
                    String[] values = line.split(",");
                    if (values.length != 5) throw new IllegalArgumentException("It needs 5 values.");
                    results.add(new Result(names.toCurrent(values[0].trim()), values[1].trim(), Integer.parseInt(values[2].trim()),
                            Integer.parseInt(values[3].trim()), readBoolean(values[4].trim())));
                }
            } catch (IllegalArgumentException | DateTimeParseException e) {
                throw new IOException("\"" + line + "\" in " + file + " cannot be read. " + e.getMessage(), e);
            }
        }
        if (season == null || date == null || results.isEmpty()) {
            throw new IOException(file + " needs a season, a date and the results of the players.");
        }
        return new SeasonResults(season, date, newPlayers, results, rules);
    }

    private static boolean readBoolean(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("The last value has to be true or false.");
        };
    }

    /** Adds this season to the statistics, and calculates the new ranks. */
    public void addTo(StatData data) {
        if (data.seasons.stream().anyMatch(existing -> existing.name().equals(season))) {
            throw new IllegalArgumentException("The statistics already contain " + season + ".");
        }
        for (String name : newPlayers) {
            if (indexOf(data, name) > 0) throw new IllegalArgumentException(name + " is not new.");
        }
        List<String> names = results.stream().map(Result::name).toList();
        for (String name : names) {
            if (indexOf(data, name) == 0 && !newPlayers.contains(name)) {
                throw new IllegalArgumentException(name + " is not in the statistics. Check the name, or add \"new:" + name + "\".");
            }
            if (names.indexOf(name) != names.lastIndexOf(name)) throw new IllegalArgumentException(name + " has more than one result.");
        }

        for (String name : rules.disqualified()) {
            if (!names.contains(name)) throw new IllegalArgumentException(name + " is disqualified, but has no result.");
        }

        final int winners = rules.hasWinner() ? (int) results.stream().filter(Result::won).count() : 0;
        data.seasons.add(new StatSeason(season, results.size(), date, winners, rules));
        data.players.forEach(StatPlayer::addSeason);
        for (String name : newPlayers) data.players.add(new StatPlayer(name, data.seasons.size()));

        int last = data.seasons.size() - 1;
        for (Result result : results) {
            StatPlayer player = data.player(indexOf(data, result.name()));
            player.active = true;
            // Without ranks, the season is not in the statistics of the players. Who was in a team together still counts
            if (!rules.ranked()) continue;
            player.kills[last] = result.kills();
            player.position[last] = result.position();
            player.winner[last] = result.won() && rules.hasWinner() ? 1 : 0;
            player.participation[last] = 1;
        }
        for (int i = 0; i < results.size(); i++) {
            for (int j = i + 1; j < results.size(); j++) {
                if (results.get(i).team().equals(results.get(j).team())) {
                    data.addConnection(indexOf(data, results.get(i).name()), indexOf(data, results.get(j).name()));
                }
            }
        }
        RankDetermine.rankDetermine(data);
    }

    /** @return the identifier of a player, or 0. */
    private static int indexOf(StatData data, String name) {
        for (int i = 1; i <= data.players.size(); i++) {
            if (data.player(i).name.equals(name)) return i;
        }
        return 0;
    }
}
