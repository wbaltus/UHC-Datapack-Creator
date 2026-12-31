package uhc.tools;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static uhc.tools.StatMath.fixed;
import static uhc.tools.StatMath.signed;
import static uhc.tools.StatMath.sum;

/** The statistics as pages with tables, to read on GitHub. They are made from the texts for Reddit and the statistics. */
public final class StatsPages {

    private static final String GENERATED = "<!-- Made by the tools. Do not edit this page: change the texts in Reddit, and use the command pages. -->";
    private static final String BACK = "[All statistics](README.md)";
    private static final String EMPTY = "-";

    private final StatsPost post;
    private final StatData data;

    private StatsPages(StatsPost post, StatData data) {
        this.post = post;
        this.data = data;
    }

    /** @return the text of each page. */
    public static Map<Path, String> write(Path community, StatsPost post, StatData data) {
        final StatsPages pages = new StatsPages(post, data);
        final Path folder = community.resolve("Statistics").resolve("Markdown");
        final Map<Path, String> result = new LinkedHashMap<>();
        result.put(folder.resolve("README.md"), pages.index());
        result.put(folder.resolve("rankings.md"), pages.rankings());
        result.put(folder.resolve("seasons.md"), pages.seasons());
        result.put(folder.resolve("wins.md"), pages.ranked("Most wins", "Most Wins", "Wins", "Seasons", "**Bold** means that the player was alive."));
        result.put(folder.resolve("kills.md"), pages.ranked("Most deadly", "Most deadly", "Kills", "Victims", ""));
        result.put(folder.resolve("deaths.md"), pages.deaths());
        return result;
    }

    private String index() {
        final StatSeason last = data.seasons.getLast();
        return page("Statistics of The Diorite Experts UHC", List.of(
                "Up to and including season " + last.name().substring(1) + ", which was played on " + last.date() + ".",
                String.join("\n", List.of(
                        "| Page | Contents |", "|---|---|",
                        "| [Rankings](rankings.md) | The rank of each player |",
                        "| [Seasons](seasons.md) | Winners, most kills, first and last death, first blood, iron man and new players |",
                        "| [Most wins](wins.md) | The players with the most wins |",
                        "| [Most deadly](kills.md) | Who killed whom, and what else was deadly |",
                        "| [Death tracker](deaths.md) | How each player died |"))));
    }

    private String rankings() {
        final int last = data.seasons.size() - 1;
        final List<List<String>> rows = data.players.stream().filter(player -> !Double.isNaN(player.rankPosition[last]))
                .sorted(Comparator.comparingDouble(player -> player.rankPosition[last]))
                .map(player -> {
                    final boolean isNew = last == 0 || Double.isNaN(player.rankPosition[last - 1]);
                    final double games = sum(player.participation);
                    final double kills = sum(player.kills);
                    return List.of(fixed(player.rankPosition[last], 0),
                            isNew ? "NEW" : signed(player.rankPosition[last - 1] - player.rankPosition[last], 0),
                            StatsPost.escape(player.name), fixed(player.rank, 0), fixed(games, 0), fixed(sum(player.winner), 0),
                            fixed(kills, 0), fixed(kills / games, 2), fixed(player.survivalRate, 2), lastSeason(player));
                }).toList();
        return page("Rankings", List.of(BACK, "Seasons lose weight with age, and do not count after four years.",
                table(List.of("Place", "Change", "Player", "Rank", "Games", "Wins", "Kills", "Kills per game", "Survival rate", "Last season"), rows)));
    }

    private String lastSeason(StatPlayer player) {
        String name = EMPTY;
        for (int i = 0; i < player.participation.length; i++) {
            if (player.participation[i] == 1) name = data.seasons.get(i).name();
        }
        return name;
    }

    /** One table with all lists that have a line per season. The newest season is first. */
    private String seasons() {
        final Map<String, String> columns = new LinkedHashMap<>();
        columns.put("Winner(s)", "Winners");
        columns.put("Most Kills", "Most kills");
        columns.put("First Blood", "First blood");
        columns.put("Shark Bait", "First death");
        columns.put("Last Death", "Last death");
        columns.put("Iron Man", "Iron man");
        columns.put("Debutants", "New players");
        final Map<String, Map<String, String>> values = new LinkedHashMap<>();
        columns.keySet().forEach(section -> values.put(section, post.seasons(section)));

        final List<List<String>> rows = new ArrayList<>();
        for (String season : values.get("Winner(s)").keySet()) {
            final StatSeason details = data.seasons.stream().filter(other -> other.name().equals("S" + season)).findFirst().orElse(null);
            final List<String> row = new ArrayList<>(List.of(season,
                    details == null ? EMPTY : details.date().toString(), details == null ? EMPTY : String.valueOf(details.players())));
            values.values().forEach(section -> row.add(section.getOrDefault(season, EMPTY)));
            rows.addFirst(row);
        }
        final List<String> header = new ArrayList<>(List.of("Season", "Date", "Players"));
        header.addAll(columns.values());

        final List<String> parts = new ArrayList<>(List.of(BACK,
                "**Bold** winners were alive. (W) means that the player won the season.", table(header, rows)));
        columns.forEach((section, title) -> {
            final List<String> notes = post.notes(section);
            if (!notes.isEmpty()) {
                parts.add("**Notes for " + title.toLowerCase(Locale.ROOT) + "**");
                parts.addAll(notes);
            }
        });
        return page("Seasons", parts);
    }

    private String ranked(String title, String section, String count, String items, String explanation) {
        final List<StatsPost.Entry> entries = post.ranked(section);
        final List<List<String>> rows = entries.stream().map(entry -> List.of(
                String.valueOf(StatsPost.place(entries, entry)), entry.name(), String.valueOf(entry.count()), entry.items())).toList();
        final List<String> parts = new ArrayList<>(List.of(BACK));
        if (!explanation.isEmpty()) parts.add(explanation);
        parts.add(table(List.of("Place", "Name", count, items), rows));
        parts.addAll(post.notes(section));
        return page(title, parts);
    }

    private String deaths() {
        final List<List<String>> rows = post.deaths().entrySet().stream().sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .map(player -> List.of(player.getKey(), String.join(", ", player.getValue()))).toList();
        final List<String> parts = new ArrayList<>(List.of(BACK, table(List.of("Player", "Deaths"), rows)));
        parts.addAll(post.notes("Death Tracker"));
        return page("Death tracker", parts);
    }

    private static String page(String title, Collection<String> parts) {
        return "# " + title + "\n\n" + GENERATED + "\n\n" + String.join("\n\n", parts) + "\n";
    }

    private static String table(List<String> header, List<List<String>> rows) {
        final List<String> lines = new ArrayList<>();
        lines.add("| " + String.join(" | ", header) + " |");
        lines.add("|" + "---|".repeat(header.size()));
        rows.forEach(row -> lines.add("| " + String.join(" | ", row) + " |"));
        return String.join("\n", lines);
    }
}
