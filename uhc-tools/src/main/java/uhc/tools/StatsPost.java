package uhc.tools;

import uhc.tools.SeasonReport.Death;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The statistics on Reddit, with the winners, kills and deaths of all seasons. It is a list of paragraphs, in sections. The second
 * post starts with the death tracker, which makes both about equally long.
 */
public final class StatsPost {

    private static final String SEPARATOR = "&nbsp;";
    private static final String SECOND_PART = "**Death Tracker**";
    private static final Pattern RANKED = Pattern.compile("\\*\\*\\d+(?:st|nd|rd|th)-(.+) \\((\\d+)\\):\\*\\* (.*)");
    private static final Pattern SEASON = Pattern.compile("\\*\\*Season (\\S+):\\*\\* (.*)");
    private static final Pattern TRACKED = Pattern.compile("\\*\\*(.+):\\*\\* (.*)");

    // The notes below the lists of winners and kills. The * has to be escaped on Reddit
    private static final String TIME_VICTORY = "\\*\\*";
    private static final String TRAITOR_VICTORY = "\\*\\*\\*\\*";
    private static final String AFTER_VICTORY = "\\*\\*\\*";

    /** In the death tracker, for a kill by somebody who is disqualified. */
    private static final String INVALID_KILL = "\\*\\*";

    private final List<String> paragraphs;

    public StatsPost(String firstPart, String secondPart) {
        paragraphs = new ArrayList<>(split(firstPart));
        paragraphs.add(SEPARATOR);
        paragraphs.addAll(split(secondPart));
        if (!paragraphs.contains(SECOND_PART)) throw new IllegalArgumentException("The statistics for Reddit have no " + SECOND_PART + ".");
    }

    private static List<String> split(String text) {
        return Arrays.asList(text.replace("\r\n", "\n").strip().split("\n{2,}"));
    }

    public String firstPart() {
        // Without the separator between the parts
        return String.join("\n\n", paragraphs.subList(0, paragraphs.indexOf(SECOND_PART) - 1));
    }

    public String secondPart() {
        return String.join("\n\n", paragraphs.subList(paragraphs.indexOf(SECOND_PART), paragraphs.size()));
    }

    /** @return the last season in the post, such as 52. */
    public String lastSeason() {
        final Matcher matcher = SEASON.matcher(paragraphs.get(lastSeasonRow("Winner(s)")));
        return matcher.matches() ? matcher.group(1) : "";
    }

    /** @return whether the player is in the list of players that took part. */
    public boolean knows(String player) {
        final Pattern name = Pattern.compile("(^|[ ,])" + Pattern.quote(escape(player)) + "($|[ ,])");
        return section("Debutants").stream().anyMatch(row -> name.matcher(paragraphs.get(row)).find());
    }

    public void add(SeasonReport report) {
        final String number = report.season.substring(1);
        final String title = "**Season " + number + ":** ";
        if (paragraphs.stream().anyMatch(paragraph -> paragraph.startsWith(title))) {
            throw new IllegalArgumentException("The post with statistics already contains season " + number + ".");
        }
        final List<String> winners = report.winners();
        final Function<String, String> name = player -> escape(player) + (winners.contains(player) ? " (W)" : "");
        final Function<String, String> boldIfAlive = player -> report.isAlive(player) ? "**" + escape(player) + "**" : escape(player);

        final String note = winners.isEmpty() ? "" : report.winner.equals(SeasonReport.TRAITORS) ? TRAITOR_VICTORY
                : report.captured ? TIME_VICTORY : "";
        final List<String> sortedWinners = winners.stream()
                .sorted(Comparator.comparing((String player) -> !report.isAlive(player)).thenComparing(StatsPost::sortKey)).toList();
        addSeason("Winner(s)", title + (winners.isEmpty() ? "None" : sortedWinners.stream().map(boldIfAlive).collect(Collectors.joining(", "))) + note);
        final String shortName = "S" + number;
        for (String player : sortedWinners) {
            addRanked("Most Wins", escape(player), report.isAlive(player) ? "**" + shortName + "**" : shortName);
        }

        final List<Death> deaths = report.trackedDeaths();
        for (Death death : deaths) {
            final String killer = report.killer(death);
            final boolean isInvalid = killer != null && report.rules.isDisqualified(killer);
            if (!death.cause().equals(SeasonReport.RETIREMENT) && !isInvalid) {
                addRanked("Most deadly", escape(killer == null ? death.cause() : killer),
                        escape(death.victim()) + " (" + shortName + ")" + (death.afterVictory() ? AFTER_VICTORY : ""));
            }
            track(escape(death.victim()), shortName + ": " + escape(death.cause())
                    + (report.isTraitorKill(death) ? " (Traitor kill)" : report.isTeamKill(death) ? " (Team kill)" : "") + (isInvalid ? INVALID_KILL : ""));
        }

        final int most = report.players().stream().mapToInt(player -> report.kills(player, true)).max().orElse(0);
        addSeason("Most Kills", title + (most == 0 ? "None" : names(report.players(), player -> report.kills(player, true) == most, StatsPost::escape)
                + " (" + most + (most == 1 ? " kill)" : " kills)")));
        addSeason("Shark Bait", title + (deaths.isEmpty() ? "None" : name.apply(deaths.getFirst().victim())));
        addSeason("Last Death", title + (deaths.isEmpty() ? "None" : name.apply(deaths.getLast().victim())));
        deaths.stream().map(report::killer).filter(killer -> killer != null && !report.rules.isDisqualified(killer)).findFirst()
                .ifPresent(killer -> addSeason("First Blood", title + name.apply(killer)));
        addSeason("Iron Man", title + (report.ironMen.isEmpty() ? "*Unknown*" : names(report.ironMen, player -> true, name)));
        addSeason("Debutants", title + (report.newPlayers.isEmpty() ? "None" : names(report.newPlayers, player -> true, name)));
    }

    private static String names(Collection<String> players, Predicate<String> filter, Function<String, String> format) {
        return players.stream().filter(filter).sorted(Comparator.comparing(StatsPost::sortKey)).map(format).collect(Collectors.joining(", "));
    }

    /** Capital letters do not matter, and names with _ at the start come last. */
    private static String sortKey(String player) {
        return player.toUpperCase(Locale.ROOT);
    }

    static String escape(String name) {
        return name.replace("_", "\\_");
    }

    /** @return the places of the paragraphs in a section, without its title. */
    private List<Integer> section(String title) {
        final List<Integer> rows = new ArrayList<>();
        boolean inside = false;
        for (int i = 0; i < paragraphs.size(); i++) {
            if (paragraphs.get(i).equals(SEPARATOR)) {
                inside = false;
            } else if (inside) {
                rows.add(i);
            } else if (paragraphs.get(i).startsWith("**" + title)) {
                inside = true;
            }
        }
        if (rows.isEmpty()) throw new IllegalArgumentException("The post with statistics has no section " + title + ".");
        return rows;
    }

    private int lastSeasonRow(String title) {
        return lastRow(title, SEASON);
    }

    private int lastRow(String title, Pattern pattern) {
        return section(title).stream().filter(row -> pattern.matcher(paragraphs.get(row)).matches()).reduce((first, second) -> second)
                .orElseThrow(() -> new IllegalArgumentException("The section " + title + " is empty."));
    }

    private void addSeason(String title, String line) {
        paragraphs.add(lastSeasonRow(title) + 1, line);
    }

    /** Adds to the line of a player in the death tracker, or makes a new line at the end. */
    private void track(String player, String text) {
        for (int row : section("Death Tracker")) {
            final Matcher matcher = TRACKED.matcher(paragraphs.get(row));
            if (matcher.matches() && matcher.group(1).equals(player)) {
                paragraphs.set(row, paragraphs.get(row) + ", " + text);
                return;
            }
        }
        paragraphs.add(lastRow("Death Tracker", TRACKED) + 1, "**" + player + ":** " + text);
    }

    record Entry(String name, int count, String items) {}

    static int place(List<Entry> entries, Entry entry) {
        return 1 + (int) entries.stream().filter(other -> other.count() > entry.count()).count();
    }

    // ---- Reading ----

    /** @return the text of each season in a section. */
    Map<String, String> seasons(String title) {
        final Map<String, String> result = new LinkedHashMap<>();
        matches(title, SEASON).forEach(matcher -> result.put(matcher.group(1), matcher.group(2)));
        return result;
    }

    List<Entry> ranked(String title) {
        return matches(title, RANKED).map(matcher -> new Entry(matcher.group(1), Integer.parseInt(matcher.group(2)), matcher.group(3))).toList();
    }

    /** @return the deaths of each player. A player with two lines is only returned once, with all deaths. */
    Map<String, List<String>> deaths() {
        final Map<String, List<String>> result = new LinkedHashMap<>();
        matches("Death Tracker", TRACKED).forEach(matcher -> result.computeIfAbsent(matcher.group(1), name -> new ArrayList<>()).add(matcher.group(2)));
        return result;
    }

    /** @return the notes below a section. */
    List<String> notes(String title) {
        return section(title).stream().map(paragraphs::get).filter(paragraph -> paragraph.startsWith("\\")).toList();
    }

    private Stream<Matcher> matches(String title, Pattern pattern) {
        return section(title).stream().map(row -> pattern.matcher(paragraphs.get(row))).filter(Matcher::matches);
    }

    // ---- Changing ----

    /** Adds one to the count of somebody, and puts the list in order again. Without a change in the count, the order stays the same. */
    void addRanked(String title, String name, String item) {
        final List<Integer> rows = section(title).stream().filter(row -> RANKED.matcher(paragraphs.get(row)).matches()).toList();
        final List<Entry> entries = new ArrayList<>();
        boolean found = false;
        for (int row : rows) {
            final Matcher matcher = RANKED.matcher(paragraphs.get(row));
            if (!matcher.matches()) continue;
            final int count = Integer.parseInt(matcher.group(2));
            if (matcher.group(1).equalsIgnoreCase(name)) {
                found = true;
                entries.add(new Entry(matcher.group(1), count + 1, matcher.group(3) + ", " + item));
            } else {
                entries.add(new Entry(matcher.group(1), count, matcher.group(3)));
            }
        }
        if (!found) entries.add(new Entry(name, 1, item));
        entries.sort(Comparator.comparingInt(Entry::count).reversed());

        final List<String> lines = new ArrayList<>();
        for (Entry entry : entries) {
            lines.add("**" + StatMath.ordinal(place(entries, entry)) + "-" + entry.name() + " (" + entry.count() + "):** " + entry.items());
        }
        paragraphs.subList(rows.getFirst(), rows.getLast() + 1).clear();
        paragraphs.addAll(rows.getFirst(), lines);
    }
}
