package uhc.statistics;

import java.awt.Color;
import java.awt.Rectangle;
import java.io.IOException;
import java.util.List;
import java.util.Random;

/**
 * Plots the rank of all players over time. Players with a higher position have a thicker line (RankDisplay.m).
 */
public class RankDisplay {

    private static final int LEGEND_COLUMNS = 5;
    private static final int LEGEND_ROW_HEIGHT = 15;

    public static void main(String[] args) throws IOException {
        create(StatData.load(args)).show("Rank history");
    }

    static Chart create(StatData data) {
        List<StatPlayer> players = data.players;
        int seasonAmount = data.seasons.size();
        Random random = new Random();
        Color[] colors = new Color[players.size()];
        for (int i = 0; i < colors.length; i++) colors[i] = new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256));
        double highest = players.stream().mapToDouble(player -> StatMath.max(player.rankHistory)).filter(rank -> !Double.isNaN(rank)).max().orElse(1);

        return new Chart(1000, 900, chart -> {
            int legendHeight = (players.size() + LEGEND_COLUMNS - 1) / LEGEND_COLUMNS * LEGEND_ROW_HEIGHT;
            Rectangle area = new Rectangle(60, 30, chart.getWidth() - 90, chart.getHeight() - legendHeight - 90);
            chart.axes(area, 1, seasonAmount, 0, highest * 1.05);
            chart.frame("", "", "Rank");
            for (int season = 1; season <= seasonAmount; season += 5) chart.xTick(season, data.seasons.get(season - 1).name());

            for (int i = 0; i < players.size(); i++) {
                StatPlayer player = players.get(i);
                double position = player.rankPosition[seasonAmount - 1];
                double width = Double.isNaN(position) ? 0.1 : 2 * (1 - (position - 0.5) / players.size());
                chart.series(player.rankHistory, colors[i], (float) width);

                int x = area.x + i % LEGEND_COLUMNS * area.width / LEGEND_COLUMNS;
                int y = area.y + area.height + 45 + i / LEGEND_COLUMNS * LEGEND_ROW_HEIGHT;
                chart.graphics.drawLine(x, y - 4, x + 20, y - 4);
                chart.graphics.setColor(Color.BLACK);
                chart.graphics.drawString(player.name, x + 25, y);
            }
        });
    }
}
