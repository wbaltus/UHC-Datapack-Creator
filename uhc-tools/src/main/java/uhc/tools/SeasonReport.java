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
import java.util.stream.Stream;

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
    private static final String NOBODY = "-";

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
    SeasonRules rules = SeasonRules.NONE;
    /** The first team, {@link #TRAITORS}, or {@code null} if there is none. With some rules, they do not win: see {@link #winners}. */
    String winner;
    /** Whether the Control Point was captured. This is called a Time Victory on Reddit. */
    boolean captured;

    // ---- Results ----

    /** @return the season as a number. Parts such as S45A are 45.1 in the files of the community. */
    public double number() {
        final String name = season.substring(1);
        final char part = name.charAt(name.length() - 1);
        return Double.parseDouble(Character.isLetter(part) ? name.substring(0, name.length() - 1) + "." + (part - 'A' + 1) : name);
    }

    public List<String> players() {
        return teams.values().stream().flatMap(List::stream).toList();
    }

    public List<String> winners() {
        return rules.hasWinner() ? firstPlayers() : List.of();
    }

    /** The players who are first, also if they do not get the win. */
    private List<String> firstPlayers() {
        return firstTeam().stream().filter(player -> !rules.isDisqualified(player)).toList();
    }

    private List<String> firstTeam() {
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

    /** @return whether somebody killed a player on the same side. Such a kill does not count. All traitors are on the same side. */
    public boolean isTeamKill(Death death) {
        final String killer = killer(death);
        final boolean isTraitor = traitors.contains(killer);
        if (isTraitor != traitors.contains(death.victim())) return false;
        return isTraitor || isInSameTeam(killer, death.victim());
    }

    /**
     * The deaths that count for the lists on Reddit. If the last kill of the match is on somebody on the same side, after the victory,
     * it is neither a kill nor a death: the winners only end the match that way.
     */
    public List<Death> trackedDeaths() {
        final List<Death> tracked = new ArrayList<>(deaths);
        for (Death death : deaths.reversed()) {
            if (killer(death) == null) continue;
            if (!death.afterVictory() || !isTeamKill(death)) break;
            tracked.remove(death);
        }
        return tracked;
    }

    private boolean isInSameTeam(String player1, String player2) {
        return player1 != null && teams.values().stream().anyMatch(team -> team.contains(player1) && team.contains(player2));
    }

    /** @param all whether kills after the victory count. They do for Reddit, but not for the ranks. */
    public int kills(String player, boolean all) {
        if (rules.isDisqualified(player)) return 0;
        return (int) deaths.stream().filter(death -> (all || !death.afterVictory()) && player.equals(killer(death)) && !isTeamKill(death)).count();
    }

    /**
     * The players who are dead get a position in the order of their deaths. Living winners are first, and the other living players
     * share the last position of the living. Disqualified players are last.
     */
    public SeasonResults toResults() {
        final List<String> players = players();
        final List<String> winners = winners();
        final List<String> first = firstPlayers();
        final List<String> dead = Stream.concat(rules.disqualified().stream(), deaths.stream().filter(death -> !death.afterVictory())
                .map(Death::victim).filter(victim -> !rules.isDisqualified(victim))).toList();
        final List<Result> results = new ArrayList<>();
        teams.forEach((team, members) -> {
            for (String player : members) {
                final int position;
                if (dead.contains(player)) {
                    position = players.size() - dead.indexOf(player);
                } else {
                    position = first.contains(player) ? 1 : players.size() - dead.size();
                }
                results.add(new Result(player, team, kills(player, false), position, winners.contains(player)));
            }
        });
        return new SeasonResults(season, date, List.copyOf(newPlayers), results, rules);
    }

    // ---- File ----

    /** @param names changes old names of players to their current name. */
    public static SeasonReport read(Path file, PreviousNames names) throws IOException {
        final SeasonReport report = new SeasonReport();
        boolean decided = false;
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank() || line.startsWith("//")) continue;
            try {
                final String[] parts = line.split(":", 2);
                if (parts.length < 2) throw new IllegalArgumentException("It needs a name, such as death:, before the values.");
                final List<String> values = List.of(parts[1].trim().split("\\s*,\\s*"));
                final List<String> players = values.equals(List.of(NOBODY)) ? List.of() : names.toCurrent(values);
                switch (parts[0]) {
                    case "season" -> report.season = values.getFirst();
                    case "date" -> report.date = LocalDate.parse(values.getFirst());
                    case "new" -> report.newPlayers.addAll(players);
                    case "team" -> report.teams.put(values.getFirst(), names.toCurrent(values.subList(1, values.size())));
                    case "rule" -> report.rules = SeasonRules.parse(values);
                    case "traitor" -> report.traitors.addAll(players);
                    case "iron" -> report.ironMen.addAll(players);
                    case "death" -> {
                        if (values.size() != 2) throw new IllegalArgumentException("It needs a player and a cause.");
                        report.deaths.add(new Death(names.toCurrent(values.get(0)), names.causeToCurrent(values.get(1)), decided));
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
        if (season == null || !season.matches("S\\d+(\\.\\d+|[A-Z])?")) throw new IllegalArgumentException("The season has to look like S62.");
        if (date == null) throw new IllegalArgumentException("The date is missing.");
        if (players.size() < 2) throw new IllegalArgumentException("It needs at least two players.");
        if (new LinkedHashSet<>(players).size() != players.size()) throw new IllegalArgumentException("A player is in more than one team.");
        checkPlayers(players, newPlayers);
        checkPlayers(players, traitors);
        checkPlayers(players, ironMen);
        checkPlayers(players, rules.disqualified());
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
        if (!rules.format().isEmpty()) lines.add("rule:" + String.join(",", rules.format()));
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
