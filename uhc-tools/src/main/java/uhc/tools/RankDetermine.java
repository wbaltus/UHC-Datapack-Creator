package uhc.tools;

import java.time.LocalDate;
import java.time.Period;
import java.util.Arrays;

/**
 * Calculates the rank of all players (RankDetermine.m). Seasons lose weight with age and expire after four years.
 */
public final class RankDetermine {

    private static final double EXPIRATION_MONTHS = 48;

    private RankDetermine() {
    }

    public static void rankDetermine(StatData data) {
        int seasonAmount = data.seasons.size();
        int last = seasonAmount - 1;
        LocalDate lastDate = data.seasons.get(last).date();

        double[] weight = new double[seasonAmount];
        double[] seasonKills = new double[seasonAmount];
        for (int i = 0; i < seasonAmount; i++) {
            weight[i] = weight(data.seasons.get(i).date(), lastDate);
            for (StatPlayer player : data.players) {
                if (!data.seasons.get(i).rules().isDisqualified(player.name)) seasonKills[i] += player.kills[i];
            }
        }

        for (StatPlayer player : data.players) {
            double[] survivalRate = StatPlayer.nan(seasonAmount);
            player.performanceScore = StatPlayer.nan(seasonAmount);
            double weightedPerformance = 0;
            double weightedParticipation = 0;
            for (int i = 0; i < seasonAmount; i++) {
                StatSeason season = data.seasons.get(i);
                if (!season.rules().ranked()) continue;
                weightedParticipation += weight[i] * player.participation[i];
                if (Double.isNaN(player.position[i])) continue;
                if (season.rules().isDisqualified(player.name)) {
                    survivalRate[i] = 0;
                    player.performanceScore[i] = 0;
                    continue;
                }

                survivalRate[i] = (season.players() - player.position[i]) / (season.players() - 1);
                double won = season.rules().hasWinner() ? player.winner[i] : 0;
                double performance = (player.kills[i] + won * survivalRate[i]) / (seasonKills[i] + season.teamAmount());
                player.performanceScore[i] = performance * 0.5 * season.players() + survivalRate[i];
                weightedPerformance += weight[i] * player.performanceScore[i];
            }

            player.survivalRate = StatMath.mean(StatMath.withoutNaN(survivalRate));
            player.rank = weightedParticipation != 0 ? 100 * weightedPerformance / (weightedParticipation + 2.5) : Double.NaN;
            player.rankHistory[last] = player.rank;
        }

        // Players with an equal rank share the best position
        double[] ranks = data.players.stream().mapToDouble(player -> player.rank).toArray();
        for (StatPlayer player : data.players) {
            player.rankPosition[last] = Double.isNaN(player.rank) ? Double.NaN
                    : 1 + Arrays.stream(ranks).filter(rank -> rank > player.rank).count();
        }
    }

    /** @return how much a season counts, from 1 for a new season to 0 after four years. */
    static double weight(LocalDate season, LocalDate last) {
        return Math.max((EXPIRATION_MONTHS - monthsBetween(season, last)) / EXPIRATION_MONTHS, 0);
    }

    /** Whole months between two dates, rounded up if more than 15 days remain. */
    static long monthsBetween(LocalDate start, LocalDate end) {
        Period period = Period.between(start, end);
        return period.toTotalMonths() + (period.getDays() > 15 ? 1 : 0);
    }
}
