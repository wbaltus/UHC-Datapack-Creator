package uhc.statistics;

import java.awt.BasicStroke;
import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Visualizes which players have been in a team together (PlayerConnections.m).
 */
public class PlayerConnections {

    private static final boolean ACTIVE_ONLY = true;

    public static void main(String[] args) throws IOException {
        create(StatData.load(args)).show("Player connections");
    }

    static Chart create(StatData data) {
        List<Integer> players = new ArrayList<>();
        for (int i = 1; i <= data.players.size(); i++) {
            if (!ACTIVE_ONLY || data.player(i).active) players.add(i);
        }
        double[][] positions = TeamConnectivityDiagram.randomPositions(players.size(), new Random());

        return new Chart(800, 800, chart -> {
            chart.squareAxes(-0.2, 2.2);
            chart.graphics.setColor(Chart.BLUE);
            chart.graphics.setStroke(new BasicStroke(0.5f));
            for (int[] connection : data.connections) {
                int player1 = players.indexOf(connection[0]);
                int player2 = players.indexOf(connection[1]);
                if (player1 >= 0 && player2 >= 0) {
                    chart.line(positions[player1][0], positions[player1][1], positions[player2][0], positions[player2][1]);
                }
            }
            for (int i = 0; i < players.size(); i++) {
                double[] position = positions[i];
                chart.graphics.setColor(Chart.BLUE);
                chart.graphics.fillOval((int) chart.x(position[0]) - 3, (int) chart.y(position[1]) - 3, 6, 6);
                chart.graphics.setColor(Color.BLACK);
                chart.centered(data.player(players.get(i)).name, chart.x(position[0]), chart.y(position[1] + (position[1] <= 1 ? -0.08 : 0.08)));
            }
        });
    }
}
