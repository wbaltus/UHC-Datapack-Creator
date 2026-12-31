package uhc.statistics;

import uhc.statistics.GeneticAlgorithm.Listener;
import uhc.statistics.GeneticAlgorithm.Phase;
import uhc.statistics.TeamFunctions.Settings;

import java.awt.Color;
import java.awt.Rectangle;

/**
 * Listeners that show the progress of the genetic algorithm. They are optional, and can be passed to TeamSelectorV2.optimizeTeams.
 */
public final class TeamPlots {

    private TeamPlots() {
    }

    /** Bar chart with the current best team of each player (teamAssign.m). */
    public static Listener teamAssign(String[] names, int teamNumber) {
        return new BarChart("Current best team placement") {
            @Override
            double[] values(int[] teams) {
                double[] values = new double[teams.length];
                for (int i = 0; i < teams.length; i++) values[i] = teams[i];
                return values;
            }

            @Override
            void draw(Chart chart, double[] values) {
                chart.axes(new Rectangle(60, 40, chart.getWidth() - 90, chart.getHeight() - 180), 0.5, values.length + 0.5, 0, teamNumber);
                chart.frame("Current best team placement", "", "Team placement");
                for (int i = 0; i < values.length; i++) {
                    chart.bar(i + 1, values[i]);
                    chart.xTickVertical(i + 1, names[i]);
                }
            }
        };
    }

    /** Bar chart with the score deviation of each team, and the allowed deviations (teamProgress.m). */
    public static Listener teamProgress(double[] scores, int teamNumber, Settings settings) {
        return new BarChart("Score deviation") {
            @Override
            double[] values(int[] teams) {
                double[] values = TeamFunctions.getTeamScore(teams, scores, teamNumber, settings.teamSize);
                double mean = StatMath.mean(values);
                for (int i = 0; i < values.length; i++) values[i] -= mean;
                return values;
            }

            @Override
            void draw(Chart chart, double[] values) {
                chart.axes(new Rectangle(60, 40, chart.getWidth() - 90, chart.getHeight() - 100), 0.5, values.length + 0.5,
                        -settings.lowerTolerance - 5, settings.upperTolerance + 5);
                chart.frame("", "Team", "Score Deviation");
                for (int i = 0; i < values.length; i++) {
                    chart.bar(i + 1, values[i]);
                    chart.xTick(i + 1, Integer.toString(i + 1));
                }
                chart.horizontalLine(settings.upperBound, Color.RED, false);
                chart.horizontalLine(-settings.lowerBound, Color.RED, false);
                chart.horizontalLine(settings.upperTolerance, Color.RED, true);
                chart.horizontalLine(-settings.lowerTolerance, Color.RED, true);
            }
        };
    }

    /** Shows the connectivity diagram of the best composition when the algorithm is done (gaoutfun.m). */
    public static Listener connectivityDiagram(String[] names) {
        return (phase, best) -> {
            if (phase != Phase.DONE) return;
            System.out.println("Algorithm successfully executed!");
            TeamConnectivityDiagram.show(best, names);
        };
    }

    /** Opens a window at the start of the algorithm and updates it every generation. */
    private abstract static class BarChart implements Listener {

        private final String title;
        private volatile double[] current;
        private Chart chart;

        BarChart(String title) {
            this.title = title;
        }

        abstract double[] values(int[] teams);

        abstract void draw(Chart chart, double[] values);

        @Override
        public void update(Phase phase, int[] best) {
            current = values(best);
            if (chart == null) chart = new Chart(700, 500, panel -> draw(panel, current)).show(title);
            else chart.repaint();
        }
    }
}
