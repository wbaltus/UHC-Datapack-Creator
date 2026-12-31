package uhc.statistics;

import java.util.Arrays;

/**
 * Statistics of one player. Every array has one entry per season; NaN marks seasons without a value.
 */
public class StatPlayer {

    public final String name;
    public boolean active;
    public double rank = Double.NaN;
    public double survivalRate = Double.NaN;

    /** 1 if the player took part in the season, otherwise 0. */
    public double[] participation;
    public double[] kills;
    public double[] position;
    /** 1 if the player won the season, otherwise 0. */
    public double[] winner;
    public double[] rankHistory;
    public double[] rankPosition;
    public double[] performanceScore;

    public StatPlayer(String name, int seasons) {
        this.name = name;
        participation = new double[seasons];
        kills = new double[seasons];
        position = nan(seasons);
        winner = new double[seasons];
        rankHistory = nan(seasons);
        rankPosition = nan(seasons);
        performanceScore = nan(seasons);
    }

    /** Adds an empty season to every array. */
    public void addSeason() {
        participation = append(participation, 0);
        kills = append(kills, 0);
        position = append(position, Double.NaN);
        winner = append(winner, 0);
        rankHistory = append(rankHistory, Double.NaN);
        rankPosition = append(rankPosition, Double.NaN);
        performanceScore = append(performanceScore, Double.NaN);
    }

    private static double[] append(double[] values, double value) {
        double[] extended = Arrays.copyOf(values, values.length + 1);
        extended[values.length] = value;
        return extended;
    }

    static double[] nan(int length) {
        double[] values = new double[length];
        Arrays.fill(values, Double.NaN);
        return values;
    }
}
