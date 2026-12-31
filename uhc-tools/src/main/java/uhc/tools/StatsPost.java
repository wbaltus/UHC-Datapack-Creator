package uhc.tools;

import uhc.tools.SeasonReport.Death;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** The post on Reddit with the winners, kills and deaths of all seasons. It is a list of paragraphs, in sections. */
public final class StatsPost {

    private static final String SEPARATOR = "&nbsp;";
    private static final Pattern RANKED = Pattern.compile("\\*\\*\\d+(?:st|nd|rd|th)-(.+) \\((\\d+)\\):\\*\\* (.*)");
    private static final Pattern SEASON = Pattern.compile("\\*\\*Season (\\S+):\\*\\* .*");
    private static final Pattern TRACKED = Pattern.compile("\\*\\*(.+):\\*\\* (.*)");

    // The notes below the lists of winners and kills. The * has to be escaped on Reddit
    private static final String TIME_VICTORY = "\\*\\*";
    private static final String TRAITOR_VICTORY = "\\*\\*\\*\\*";
    private static final String AFTER_VICTORY = "\\*\\*\\*";

    private final List<String> paragraphs;

    public StatsPost(String text) {
        paragraphs = new ArrayList<>(Arrays.asList(text.replace("\r\n", "\n").split("\n\n")));
    }

    public String text() {
        return String.join("\n\n", paragraphs);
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

        final String note = report.winner == null ? "" : report.winner.equals(SeasonReport.TRAITORS) ? TRAITOR_VICTORY
                : report.captured ? TIME_VICTORY : "";
        final List<String> sortedWinners = winners.stream()
                .sorted(Comparator.comparing((String player) -> !report.isAlive(player)).thenComparing(StatsPost::sortKey)).toList();
        addSeason("Winner(s)", title + (winners.isEmpty() ? "None" : sortedWinners.stream().map(boldIfAlive).collect(Collectors.joining(", "))) + note);
        final String shortName = "S" + number;
        for (String player : sortedWinners) {
            addRanked("Most Wins", escape(player), report.isAlive(player) ? "**" + shortName + "**" : shortName);
        }

        for (Death death : report.deaths) {
            final String killer = report.killer(death);
            if (!death.cause().equals(SeasonReport.RETIREMENT)) {
                addRanked("Most deadly", escape(killer == null ? death.cause() : killer),
                        escape(death.victim()) + " (" + shortName + ")" + (death.afterVictory() ? AFTER_VICTORY : ""));
            }
            track(escape(death.victim()), shortName + ": " + escape(death.cause())
                    + (report.isTraitorKill(death) ? " (Traitor kill)" : report.isTeamKill(death) ? " (Team kill)" : ""));
        }

        final int most = report.players().stream().mapToInt(player -> report.kills(player, true)).max().orElse(0);
        addSeason("Most Kills", title + (most == 0 ? "None" : names(report.players(), player -> report.kills(player, true) == most, StatsPost::escape)
                + " (" + most + (most == 1 ? " kill)" : " kills)")));
        addSeason("Shark Bait", title + (report.deaths.isEmpty() ? "None" : name.apply(report.deaths.getFirst().victim())));
        addSeason("Last Death", title + (report.deaths.isEmpty() ? "None" : name.apply(report.deaths.getLast().victim())));
        report.deaths.stream().map(report::killer).filter(Objects::nonNull).findFirst()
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

    private static String escape(String name) {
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

    private record Entry(String name, int count, String items) {}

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
            final int place = 1 + (int) entries.stream().filter(other -> other.count() > entry.count()).count();
            lines.add("**" + StatMath.ordinal(place) + "-" + entry.name() + " (" + entry.count() + "):** " + entry.items());
        }
        paragraphs.subList(rows.getFirst(), rows.getLast() + 1).clear();
        paragraphs.addAll(rows.getFirst(), lines);
    }
}
