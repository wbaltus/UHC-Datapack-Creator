package uhc.statistics;

import java.awt.Color;
import java.awt.Rectangle;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Plots the number of players per season (playersPerSeason.m).
 */
public class PlayersPerSeason {

    public static void main(String[] args) throws IOException {
        create(StatData.load(args)).show("Players per season");
    }

    static Chart create(StatData data) {
        List<StatSeason> seasons = data.seasons;
        double[] players = seasons.stream().mapToDouble(StatSeason::players).toArray();
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH);
        return new Chart(900, 500, chart -> {
            chart.axes(new Rectangle(60, 40, chart.getWidth() - 100, chart.getHeight() - 100), 1, seasons.size(), 0, StatMath.max(players) + 1);
            chart.frame("Change in number of players per season over time", "Date", "Number of players");
            int ticks = (seasons.size() + 9) / 10;
            for (int i = 0; i < ticks; i++) {
                int season = ticks == 1 ? seasons.size() : (int) Math.ceil(1 + i * (seasons.size() - 1.0) / (ticks - 1));
                chart.xTick(season, seasons.get(season - 1).date().format(format));
            }
            chart.series(players, Color.BLUE, 1.5f);
        });
    }
}
