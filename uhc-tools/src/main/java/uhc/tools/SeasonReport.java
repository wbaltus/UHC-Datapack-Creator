package uhc.tools;

import uhc.tools.SeasonResults.Result;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything that happened in a season, from a text file that is made from the server log. The kills, positions and winners are
 * calculated from it, so a correction only has to be made in one place.
 */
public final class SeasonReport {

    static final String TRAITORS = "Traitors";
    /** The cause for players who left and did not come back. */
    static final String RETIREMENT = "Retirement";
    private static final String LAST_ALIVE = "last_alive";
    private static final String CONTROL_POINT = "control_point";
    private static final String NONE = "none";

    /** @param cause a player, the wolf of a player, or something else such as Gravity. */
    public record Death(String victim, String cause, boolean afterVictory) {}

    String season;
    LocalDate date;
    /** Players that are not in the statistics yet, in the order of their identifiers. */
    final List<String> newPlayers = new ArrayList<>();
    final Map<String, List<String>> teams = new LinkedHashMap<>();
    final Set<String> traitors = new LinkedHashSet<>();
    final Set<String> ironMen = new LinkedHashSet<>();
    /** The deaths after which a player did not come back, in order. */
    final List<Death> deaths = new ArrayList<>();
    /** The winning team, {@link #TRAITORS}, or {@code null} if nobody won. */
    String winner;
    /** Whether the Control Point was captured. This is called a Time Victory on Reddit. */
    boolean captured;

    // ---- Results ----

    public List<String> players() {
        return teams.values().stream().flatMap(List::stream).toList();
    }

    public List<String> winners() {
        if (winner == null) return List.of();
        if (winner.equals(TRAITORS)) return players().stream().filter(traitors::contains).toList();
        return teams.get(winner).stream().filter(player -> !traitors.contains(player)).toList();
    }

    /** @return whether the player was alive when the season was decided. */
    public boolean isAlive(String player) {
        return deaths.stream().noneMatch(death -> !death.afterVictory() && death.victim().equals(player));
    }

    /** @return the player who gets the kill, or {@code null}. */
    public String killer(Death death) {
        for (String player : players()) {
            if (death.cause().equals(player) || death.cause().equalsIgnoreCase(possessive(player) + " wolf")) return player;
        }
        return null;
    }

    static String possessive(String player) {
        return player + (player.endsWith("s") ? "'" : "'s");
    }

    /** @return whether a traitor killed a loyal teammate. */
    public boolean isTraitorKill(Death death) {
        final String killer = killer(death);
        return isInSameTeam(killer, death.victim()) && traitors.contains(killer) && !traitors.contains(death.victim());
    }

    /** @return whether somebody killed a teammate that was on the same side. Such a kill does not count. */
    public boolean isTeamKill(Death death) {
        final String killer = killer(death);
        return isInSameTeam(killer, death.victim()) && traitors.contains(killer) == traitors.contains(death.victim());
    }

    private boolean isInSameTeam(String player1, String player2) {
        return player1 != null && teams.values().stream().anyMatch(team -> team.contains(player1) && team.contains(player2));
    }

    /** @param all whether kills after the victory count. They do for Reddit, but not for the ranks. */
    public int kills(String player, boolean all) {
        return (int) deaths.stream().filter(death -> (all || !death.afterVictory()) && player.equals(killer(death)) && !isTeamKill(death)).count();
    }

    /**
     * The players who are dead get a position in the order of their deaths. Living winners are first, and the other living players
     * share the last position of the living.
     */
    public SeasonResults toResults() {
        final List<String> players = players();
        final List<String> winners = winners();
        final List<String> dead = deaths.stream().filter(death -> !death.afterVictory()).map(Death::victim).toList();
        final List<Result> results = new ArrayList<>();
        teams.forEach((team, members) -> {
            for (String player : members) {
                final int position;
                if (dead.contains(player)) {
                    position = players.size() - dead.indexOf(player);
                } else {
                    position = winners.contains(player) ? 1 : players.size() - dead.size();
                }
                results.add(new Result(player, team, kills(player, false), position, winners.contains(player)));
            }
        });
        return new SeasonResults(season, date, List.copyOf(newPlayers), results);
    }

    // ---- File ----

    public static SeasonReport read(Path file) throws IOException {
        final SeasonReport report = new SeasonReport();
        boolean decided = false;
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank() || line.startsWith("//")) continue;
            try {
                final String[] parts = line.split(":", 2);
                if (parts.length < 2) throw new IllegalArgumentException("It needs a name, such as death:, before the values.");
                final List<String> values = List.of(parts[1].trim().split("\\s*,\\s*"));
                switch (parts[0]) {
                    case "season" -> report.season = values.getFirst();
                    case "date" -> report.date = LocalDate.parse(values.getFirst());
                    case "new" -> report.newPlayers.addAll(values);
                    case "team" -> report.teams.put(values.getFirst(), values.subList(1, values.size()));
                    case "traitor" -> report.traitors.addAll(values);
                    case "iron" -> report.ironMen.addAll(values);
                    case "death" -> {
                        if (values.size() != 2) throw new IllegalArgumentException("It needs a player and a cause.");
                        report.deaths.add(new Death(values.get(0), values.get(1), decided));
                    }
                    case "victory" -> {
                        if (decided) throw new IllegalArgumentException("There can be only one victory.");
                        decided = true;
                        report.readVictory(values);
                    }
                    default -> throw new IllegalArgumentException("\"" + parts[0] + "\" is not known.");
                }
            } catch (IllegalArgumentException | DateTimeParseException e) {
                throw new IOException("\"" + line + "\" in " + file + " cannot be read. " + e.getMessage(), e);
            }
        }
        if (!decided) throw new IOException(file + " has no victory. Use victory:none if nobody won.");
        try {
            report.check();
        } catch (IllegalArgumentException e) {
            throw new IOException(file + " is not correct. " + e.getMessage(), e);
        }
        return report;
    }

    private void readVictory(List<String> values) {
        if (values.equals(List.of(NONE))) return;
        if (values.size() != 2 || !List.of(LAST_ALIVE, CONTROL_POINT).contains(values.getFirst())) {
            throw new IllegalArgumentException("Use none, or " + LAST_ALIVE + " or " + CONTROL_POINT + " with a team or " + TRAITORS + ".");
        }
        captured = values.getFirst().equals(CONTROL_POINT);
        winner = values.get(1);
    }

    private void check() {
        final List<String> players = players();
        if (season == null || !season.matches("S\\d+(\\.\\d+)?")) throw new IllegalArgumentException("The season has to look like S62.");
        if (date == null) throw new IllegalArgumentException("The date is missing.");
        if (players.size() < 2) throw new IllegalArgumentException("It needs at least two players.");
        if (new LinkedHashSet<>(players).size() != players.size()) throw new IllegalArgumentException("A player is in more than one team.");
        checkPlayers(players, newPlayers);
        checkPlayers(players, traitors);
        checkPlayers(players, ironMen);
        final List<String> victims = deaths.stream().map(Death::victim).toList();
        checkPlayers(players, victims);
        for (String victim : victims) {
            if (victims.indexOf(victim) != victims.lastIndexOf(victim)) throw new IllegalArgumentException(victim + " died more than once.");
        }
        if (winner != null && !winner.equals(TRAITORS) && !teams.containsKey(winner)) {
            throw new IllegalArgumentException("The winner " + winner + " is not a team.");
        }
        if (TRAITORS.equals(winner) && traitors.isEmpty()) throw new IllegalArgumentException("The traitors won, but there are none.");
    }

    private static void checkPlayers(List<String> players, Iterable<String> names) {
        for (String name : names) {
            if (!players.contains(name)) throw new IllegalArgumentException(name + " is not in a team.");
        }
    }

    /** @param notes comments per victim, for deaths that somebody has to check. */
    public List<String> toLines(Map<String, String> notes) {
        final List<String> lines = new ArrayList<>();
        lines.add("// Check this file, and correct it where needed. The kills, positions and winners are calculated from it.");
        lines.add("season:" + season);
        lines.add("date:" + date);
        newPlayers.forEach(player -> lines.add("new:" + player));
        teams.forEach((team, members) -> lines.add("team:" + team + "," + String.join(",", members)));
        traitors.forEach(player -> lines.add("traitor:" + player));
        ironMen.forEach(player -> lines.add("iron:" + player));
        lines.add("// Player and cause, in the order in which they died. Deaths below the victory do not count for the ranks.");
        deaths.stream().filter(death -> !death.afterVictory()).forEach(death -> addDeath(lines, death, notes));
        lines.add("victory:" + (winner == null ? NONE : (captured ? CONTROL_POINT : LAST_ALIVE) + "," + winner));
        deaths.stream().filter(Death::afterVictory).forEach(death -> addDeath(lines, death, notes));
        return lines;
    }

    private static void addDeath(List<String> lines, Death death, Map<String, String> notes) {
        if (notes.containsKey(death.victim())) lines.add("// " + notes.get(death.victim()));
        lines.add("death:" + death.victim() + "," + death.cause());
    }
}
