package uhc.statistics;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static uhc.statistics.StatMath.fixed;
import static uhc.statistics.StatMath.max;
import static uhc.statistics.StatMath.min;
import static uhc.statistics.StatMath.ordinal;
import static uhc.statistics.StatMath.signed;
import static uhc.statistics.StatMath.sum;

/**
 * Creates the ranking post for Reddit (RedditText.m).
 */
public final class RedditText {

    private static final String PERSONAL_BEST = " **- PB!**";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private RedditText() {
    }

    public static List<String> redditText(StatData data) {
        int last = data.seasons.size() - 1;
        List<StatPlayer> ranked = data.players.stream()
                .filter(player -> !Double.isNaN(player.rankPosition[last]))
                .sorted(Comparator.comparingDouble(player -> player.rankPosition[last]))
                .toList();

        List<String> text = new ArrayList<>();
        int tied = 0;   // Number of players before this one with the same position
        for (int i = 0; i < ranked.size(); i++) {
            StatPlayer player = ranked.get(i);
            boolean sharesPosition = i > 0 && ranked.get(i - 1).rankPosition[last] == player.rankPosition[last];
            tied = sharesPosition ? tied + 1 : 0;
            addPlayer(text, data.seasons, player, last, tied);
        }
        return text;
    }

    private static void addPlayer(List<String> text, List<StatSeason> seasons, StatPlayer player, int last, int tied) {
        double bestRank = max(player.rankHistory);
        double bestPosition = min(player.rankPosition);
        double bestPerformance = max(player.performanceScore);
        double mostKills = max(player.kills);
        double games = sum(player.participation);
        double kills = sum(player.kills);

        // Change compared to the previous season
        String positionChange = "NEW";
        String rankChange = "NEW";
        if (last > 0 && !Double.isNaN(player.rankPosition[last - 1])) {
            positionChange = signed(player.rankPosition[last - 1] - player.rankPosition[last], 0);
            rankChange = signed(roundAwayFromZero(player.rank - player.rankHistory[last - 1]), 0);
        }

        // Players with a rank of 0 all share a position, but are numbered individually
        double currentPosition = player.rankPosition[last] + (player.rank == 0 ? tied : 0);
        // Players that always had a rank of 0 peaked in the first season in which they had a position
        int bestRankSeason = bestRank == 0 ? firstNumber(player.rankPosition) : indicesOf(player.rankHistory, bestRank).get(0);
        List<Integer> bestPositionSeasons = indicesOf(player.rankPosition, bestPosition);
        List<Integer> playedSeasons = indicesOf(player.participation, 1);
        StatSeason lastPlayed = seasons.get(playedSeasons.get(playedSeasons.size() - 1));

        text.add("**" + fixed(currentPosition, 0) + " (" + positionChange + ") " + player.name.replace("_", "\\_") + "**"
                + (player.rankPosition[last] == bestPosition ? PERSONAL_BEST : ""));
        text.add("Rank: " + fixed(player.rank, 0) + " (" + rankChange + ") " + (player.rank == bestRank ? PERSONAL_BEST : ""));
        text.add("Number of games: " + fixed(games, 0));
        text.add("Total number of wins: " + fixed(sum(player.winner), 0));
        text.add("Best performance: " + fixed(bestPerformance, 2)
                + " (in UHC " + seasonNames(seasons, indicesOf(player.performanceScore, bestPerformance)) + ")");
        text.add("Total number of kills: " + fixed(kills, 0));
        text.add("Average number of kills: " + fixed(kills / games, 2));
        text.add("Highest number of kills in a game: " + fixed(mostKills, 0)
                + (mostKills != 0 ? " (in UHC " + seasonNames(seasons, indicesOf(player.kills, mostKills)) + ")" : ""));
        text.add("Mean Survivalrate: " + fixed(player.survivalRate, 2));
        text.add("Peak ranking score: " + fixed(bestRank, 0) + " (after UHC " + seasons.get(bestRankSeason).name() + ")");
        text.add("Highest rank: " + ordinal((int) bestPosition) + " (x" + bestPositionSeasons.size() + ", last achieved in UHC "
                + seasons.get(bestPositionSeasons.get(bestPositionSeasons.size() - 1)).name() + ")");
        text.add("Last UHC season: " + lastPlayed.name() + " (" + lastPlayed.date().format(DATE_FORMAT) + ")");
        text.add("&nbsp;");
    }

    private static double roundAwayFromZero(double value) {
        return Math.signum(value) * Math.floor(Math.abs(value) + 0.5) + 0.0;
    }

    private static int firstNumber(double[] values) {
        int index = 0;
        while (Double.isNaN(values[index])) index++;
        return index;
    }

    private static List<Integer> indicesOf(double[] values, double value) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            if (values[i] == value) indices.add(i);
        }
        return indices;
    }

    private static String seasonNames(List<StatSeason> seasons, List<Integer> indices) {
        return indices.stream().map(index -> seasons.get(index).name()).collect(Collectors.joining(", "));
    }
}
