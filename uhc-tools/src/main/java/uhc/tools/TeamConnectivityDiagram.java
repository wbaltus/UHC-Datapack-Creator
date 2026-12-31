package uhc.tools;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * Shows the heads of all players, with lines in the team color between teammates (teamConnectivityDiagram.m).
 */
public final class TeamConnectivityDiagram {

    static final Color[] COLORS = {
            new Color(255, 255, 85),    // Yellow
            new Color(85, 85, 255),     // Blue
            new Color(255, 85, 85),     // Red
            new Color(170, 0, 170),     // Purple
            new Color(85, 255, 85),     // Green
            new Color(255, 85, 255),    // Pink
            new Color(0, 0, 0),         // Black
            new Color(255, 170, 0),     // Orange
            new Color(170, 170, 170),   // Gray
            new Color(85, 255, 255),    // Aqua
            new Color(170, 0, 0),       // Dark Red
            new Color(0, 0, 170),       // Dark Blue
            new Color(0, 170, 170),     // Dark Aqua
            new Color(0, 170, 0),       // Dark Green
            new Color(85, 85, 85),      // Dark Gray
            new Color(255, 255, 255),   // White
    };
    /** Keeps the white team visible. */
    static final Color BACKGROUND = new Color(240, 240, 240);
    private static final double HEAD_SIZE = 0.12;
    private static final int TIMEOUT_MS = 5000;

    private TeamConnectivityDiagram() {
    }

    public static void show(int[] teams, String[] names) {
        BufferedImage[] heads = Arrays.stream(names).parallel().map(TeamConnectivityDiagram::retrievePlayerHead).toArray(BufferedImage[]::new);
        for (int i = 0; i < names.length; i++) {
            if (heads[i] == null) System.out.println("Could not retrieve the head of " + names[i]);
        }
        create(teams, names, heads).show("Final team composition");
    }

    /** Heads may be null, in which case only the name is shown. */
    static Chart create(int[] teams, String[] names, BufferedImage[] heads) {
        double[][] positions = randomPositions(names.length, new Random());
        Chart diagram = new Chart(788, 639, chart -> draw(chart, chart.getWidth(), teams, names, heads, positions));
        diagram.setBackground(BACKGROUND);
        return diagram;
    }

    /** Draws the diagram in the left part of a chart. Players with team 0 do not have a team yet. */
    static void draw(Chart chart, int width, int[] teams, String[] names, BufferedImage[] heads, double[][] positions) {
        chart.squareAxes(-2 * HEAD_SIZE, 2 + 2 * HEAD_SIZE, width);
        chart.graphics.setStroke(new BasicStroke(1.5f));
        for (int i = 0; i < teams.length; i++) {
            for (int j = i + 1; j < teams.length; j++) {
                if (teams[i] == 0 || teams[i] != teams[j]) continue;
                chart.graphics.setColor(COLORS[(teams[i] - 1) % COLORS.length]);
                chart.line(positions[i][0], positions[i][1], positions[j][0], positions[j][1]);
            }
        }
        for (int i = 0; i < names.length; i++) {
            double x = positions[i][0];
            double y = positions[i][1];
            if (heads[i] != null) {
                int size = (int) (chart.x(HEAD_SIZE) - chart.x(0));
                chart.graphics.drawImage(heads[i], (int) chart.x(x) - size / 2, (int) chart.y(y) - size / 2, size, size, null);
            }
            chart.graphics.setColor(Color.BLACK);
            chart.centered(names[i], chart.x(x), chart.y(y + (y <= 1 ? -HEAD_SIZE : HEAD_SIZE)) + 4);
        }
    }

    /** Positions on a circle around (1, 1) in random order. */
    static double[][] randomPositions(int amount, Random random) {
        List<Integer> order = new ArrayList<>(IntStream.rangeClosed(1, amount).boxed().toList());
        Collections.shuffle(order, random);
        return order.stream().map(i -> new double[]{Math.cos(2 * Math.PI * i / amount) + 1, Math.sin(2 * Math.PI * i / amount) + 1}).toArray(double[][]::new);
    }

    /** Downloads the head of a player, or returns null if that is not possible. */
    static BufferedImage retrievePlayerHead(String name) {
        try {
            URLConnection connection = URI.create("https://mc-heads.net/avatar/" + URLEncoder.encode(name, StandardCharsets.UTF_8)).toURL().openConnection();
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            try (InputStream stream = connection.getInputStream()) {
                return ImageIO.read(stream);
            }
        } catch (IOException e) {
            return null;
        }
    }
}
