package uhc.tools;

import uhc.tools.SeasonReport.Death;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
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

    private static final List<String> SEASON_SECTIONS = List.of("Winner(s)", "Most Kills", "Shark Bait", "Last Death", "First Blood", "Iron Man", "Debutants");
    private static final List<String> RANKED_SECTIONS = List.of("Most Wins", "Most deadly");
    private static final Pattern NOTE = Pattern.compile("(?:\\\\[*^])+$");
    private static final Pattern COUNT = Pattern.compile(" \\(\\d+ kills?\\)$");
    private static final Pattern REMARK = Pattern.compile(" \\((?!S\\d)[^)]*\\)$");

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
        return matches("Winner(s)", SEASON).map(matcher -> matcher.group(1)).reduce((first, second) -> second).orElse("");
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
            // Somebody who kills a player on the same side does not get a kill. It is only a death, with a note
            if (!death.cause().equals(SeasonReport.RETIREMENT) && !isInvalid && !report.isTeamKill(death)) {
                addRanked("Most deadly", escape(killer == null ? death.cause() : killer),
                        escape(death.victim()) + " (" + shortName + ")" + (death.afterVictory() ? AFTER_VICTORY : ""));
            }
            track(escape(death.victim()), shortName + ": " + escape(death.cause())
                    + (report.isTraitorKill(death) ? " (Traitor kill)" : report.isTeamKill(death) ? " (Team kill)" : "") + (isInvalid ? INVALID_KILL : ""));
        }

        final int most = report.players().stream().mapToInt(player -> report.kills(player, true)).max().orElse(0);
        addSeason("Most Kills", title + (most == 0 ? "None" : names(report.players(), player -> report.kills(player, true) == most, StatsPost::escape)
                + " (" + most + (most == 1 ? " kill)" : " kills)")));
        addSeason("Shark Bait", title + deaths.stream().filter(death -> !death.cause().equals(SeasonReport.RETIREMENT)).findFirst()
                .map(death -> name.apply(death.victim())).orElse("None"));
        addSeason("Last Death", title + (deaths.isEmpty() ? "None" : name.apply(deaths.getLast().victim())));
        deaths.stream().filter(death -> !report.isTeamKill(death)).map(report::killer).filter(killer -> killer != null && !report.rules.isDisqualified(killer)).findFirst()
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
        if (paragraphs.stream().noneMatch(paragraph -> paragraph.startsWith("**" + title))) {
            throw new IllegalArgumentException("The post with statistics has no section " + title + ".");
        }
        return rows;
    }

    /** @return the place after the last line with this pattern. In an empty section, this is the place before the notes. */
    private int end(String title, Pattern pattern) {
        int end = -1;
        for (int i = 0; i < paragraphs.size() && end < 0; i++) {
            if (paragraphs.get(i).startsWith("**" + title)) end = i + 1;
        }
        for (int row : section(title)) {
            if (pattern.matcher(paragraphs.get(row)).matches() || paragraphs.get(row).startsWith("*") && !paragraphs.get(row).startsWith("**")) end = row + 1;
        }
        return end;
    }

    private void addSeason(String title, String line) {
        paragraphs.add(end(title, SEASON), line);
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
        paragraphs.add(end("Death Tracker", TRACKED), "**" + player + ":** " + text);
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

    // ---- Calculating everything again ----

    /**
     * Makes all lists again from the seasons. The marks of notes that were written by hand, such as a suicide, stay if the line still says
     * the same. So does the order of players with the same count.
     */
    public void replaceSeasons(List<SeasonReport> reports) {
        final StatsPost calculated = new StatsPost(String.join("\n\n", paragraphs.subList(0, paragraphs.indexOf(SECOND_PART) - 1)), secondPart());
        calculated.clear();
        reports.forEach(calculated::add);

        for (String title : SEASON_SECTIONS) {
            final Map<String, String> old = seasons(title);
            replace(title, SEASON, calculated.seasons(title).entrySet().stream().map(season -> "**Season " + season.getKey() + ":** "
                    + keepNotes(old.getOrDefault(season.getKey(), ""), season.getValue())).toList());
        }
        for (String title : RANKED_SECTIONS) {
            final List<Entry> old = ranked(title);
            final List<String> order = old.stream().map(Entry::name).toList();
            final Map<String, String> items = new HashMap<>();
            old.forEach(entry -> List.of(entry.items().split(", ")).forEach(item -> items.put(entry.name() + withoutNotes(item), item)));
            final List<Entry> entries = calculated.ranked(title).stream()
                    .sorted(Comparator.comparingInt((Entry entry) -> -entry.count()).thenComparingInt(entry -> place(order, entry.name()))).toList();
            replace(title, RANKED, entries.stream().map(entry -> format(entries, new Entry(entry.name(), entry.count(),
                    Stream.of(entry.items().split(", ")).map(item -> keepNote(items.get(entry.name() + withoutNotes(item)), item))
                            .collect(Collectors.joining(", "))))).toList());
        }

        final String title = "Death Tracker";
        final Map<String, List<String>> old = deaths();
        final List<String> order = List.copyOf(old.keySet());
        final Map<String, String> items = new HashMap<>();
        old.forEach((name, lines) -> lines.forEach(line -> List.of(line.split(", ")).forEach(item -> items.put(name + withoutNotes(item), item))));
        replace(title, TRACKED, calculated.deaths().entrySet().stream().sorted(Comparator.comparingInt(player -> place(order, player.getKey())))
                .map(player -> "**" + player.getKey() + ":** " + Stream.of(player.getValue().getFirst().split(", "))
                        .map(item -> keepNote(items.get(player.getKey() + withoutNotes(item)), item)).collect(Collectors.joining(", "))).toList());
    }

    private static int place(List<String> order, String name) {
        return order.contains(name) ? order.indexOf(name) : order.size();
    }

    private static String withoutNotes(String text) {
        return REMARK.matcher(NOTE.matcher(text).replaceAll("")).replaceAll("");
    }

    /** @return the calculated text, with the remark and the mark that only the old text has. */
    private static String keepNote(String old, String calculated) {
        if (old == null || NOTE.matcher(calculated).find()) return calculated;
        final String withRemark = NOTE.matcher(old).replaceAll("");
        final String remark = withRemark.substring(withoutNotes(old).length());
        final String mark = old.substring(withRemark.length());
        // Remarks about a kill and marks for kills after the victory are calculated, so an old one is not correct anymore
        return calculated + (remark.contains("kill)") || !withoutNotes(calculated).equals(calculated) ? "" : remark)
                + (mark.equals(AFTER_VICTORY) ? "" : mark);
    }

    /** Players in another order, or the mark of a note, are not a difference. */
    private static String keepNotes(String old, String calculated) {
        final boolean isUnknown = calculated.startsWith("*Unknown*") && old.startsWith("*") && !old.startsWith("**");
        return isUnknown || parts(old).equals(parts(calculated)) ? old : calculated;
    }

    private static List<String> parts(String text) {
        final String plain = NOTE.matcher(text).replaceAll("").replace("\\", "");
        final Matcher count = COUNT.matcher(plain);
        final String names = count.find() ? plain.substring(0, count.start()) + ", " + count.group() : plain;
        return Stream.of(names.split(", ")).sorted().toList();
    }

    private void clear() {
        SEASON_SECTIONS.forEach(title -> replace(title, SEASON, List.of()));
        RANKED_SECTIONS.forEach(title -> replace(title, RANKED, List.of()));
        replace("Death Tracker", TRACKED, List.of());
    }

    /** Replaces the lines of a section. Its title and notes stay. */
    private void replace(String title, Pattern pattern, List<String> lines) {
        final List<Integer> rows = section(title).stream().filter(row -> pattern.matcher(paragraphs.get(row)).matches()).toList();
        final int start = rows.isEmpty() ? end(title, pattern) : rows.getFirst();
        rows.reversed().forEach(row -> paragraphs.remove((int) row));
        paragraphs.addAll(start, lines);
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
        for (Entry entry : entries) lines.add(format(entries, entry));
        replace(title, RANKED, lines);
    }

    private static String format(List<Entry> entries, Entry entry) {
        return "**" + StatMath.ordinal(place(entries, entry)) + "-" + entry.name() + " (" + entry.count() + "):** " + entry.items();
    }
}
