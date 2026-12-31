package uhc.statistics;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Box plot of the rank history of each active player (ScoreStatistics.m).
 */
public class ScoreStatistics {

    /** Values of a box. The whiskers reach to the last value within 1.5 times the height of the box. */
    record Box(double lowerQuartile, double median, double upperQuartile, double lowerWhisker, double upperWhisker, double[] outliers) {

        static Box of(double[] values) {
            double[] sorted = values.clone();
            Arrays.sort(sorted);
            double lower = StatMath.quantile(sorted, 0.25);
            double upper = StatMath.quantile(sorted, 0.75);
            double range = 1.5 * (upper - lower);
            double[] inside = Arrays.stream(sorted).filter(value -> value >= lower - range && value <= upper + range).toArray();
            double[] outliers = Arrays.stream(sorted).filter(value -> value < lower - range || value > upper + range).toArray();
            return new Box(lower, StatMath.median(sorted), upper, Math.min(inside[0], lower), Math.max(inside[inside.length - 1], upper), outliers);
        }
    }

    public static void main(String[] args) throws IOException {
        StatData data = StatData.load(args);
        double[] ranks = players(data).stream().flatMapToDouble(player -> Arrays.stream(StatMath.withoutNaN(player.rankHistory))).toArray();
        System.out.println("Mean rank: " + StatMath.fixed(StatMath.mean(ranks), 2));
        create(data).show("Score statistics");
    }

    private static List<StatPlayer> players(StatData data) {
        return data.players.stream().filter(player -> player.active && StatMath.withoutNaN(player.rankHistory).length > 0).toList();
    }

    static Chart create(StatData data) {
        List<StatPlayer> players = players(data);
        List<Box> boxes = players.stream().map(player -> Box.of(StatMath.withoutNaN(player.rankHistory))).toList();
        double highest = players.stream().mapToDouble(player -> StatMath.max(player.rankHistory)).max().orElse(1);

        return new Chart(1100, 650, chart -> {
            chart.axes(new Rectangle(60, 30, chart.getWidth() - 90, chart.getHeight() - 180), 0.5, players.size() + 0.5, -5, highest * 1.05);
            chart.frame("", "", "Rank [-]");
            chart.graphics.setStroke(new BasicStroke(1.2f));
            for (int i = 0; i < players.size(); i++) {
                Box box = boxes.get(i);
                double x = i + 1;
                chart.xTickVertical(x, players.get(i).name);
                chart.line(x, box.lowerWhisker, x, box.lowerQuartile);
                chart.line(x, box.upperQuartile, x, box.upperWhisker);
                chart.line(x - 0.12, box.lowerWhisker, x + 0.12, box.lowerWhisker);
                chart.line(x - 0.12, box.upperWhisker, x + 0.12, box.upperWhisker);
                chart.graphics.setColor(Color.BLUE);
                chart.graphics.draw(new Rectangle2D.Double(chart.x(x - 0.25), chart.y(box.upperQuartile),
                        chart.x(x + 0.25) - chart.x(x - 0.25), chart.y(box.lowerQuartile) - chart.y(box.upperQuartile)));
                chart.graphics.setColor(Color.RED);
                chart.line(x - 0.25, box.median, x + 0.25, box.median);
                for (double outlier : box.outliers) chart.centered("+", chart.x(x), chart.y(outlier) + 4);
            }
        });
    }
}
