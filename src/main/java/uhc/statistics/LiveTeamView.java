package uhc.statistics;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/**
 * A window that shows live how the teams are created. The players keep their position, and the lines between teammates
 * change each time a better composition is found.
 */
public final class LiveTeamView implements TeamProgress {

    private static final int DIAGRAM_WIDTH = 700;
    private static final int SCORES_WIDTH = 260;
    private static final int HEIGHT = 640;
    /** Time between two compositions, so that they can be followed. */
    private static final int PAUSE_MS = 150;
    /** The maximum time that all pauses together may take. */
    private static final int MAX_PAUSE_MS = 10_000;

    private String[] names;
    private double[] scores;
    private int teamSize;
    private double[][] positions;
    private BufferedImage[] heads;
    private volatile int[] teams;
    private int paused;
    private Chart chart;
    private JFrame frame;

    @Override
    public void start(String[] names, double[] scores, int teamSize) {
        prepare(names, scores, teamSize);
        if (GraphicsEnvironment.isHeadless()) return;

        SwingUtilities.invokeLater(() -> {
            frame = new JFrame("Creating teams");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.add(chart);
            frame.pack();
            moveToRight(frame);
            // Stays in front of the other windows, but the keyboard keeps working in the menu
            frame.setFocusableWindowState(false);
            frame.setAlwaysOnTop(true);
            frame.setVisible(true);
        });
        // The heads appear when they are downloaded, so that the selector does not have to wait
        for (int i = 0; i < names.length; i++) {
            int player = i;
            CompletableFuture.supplyAsync(() -> TeamConnectivityDiagram.retrievePlayerHead(names[player]))
                    .thenAcceptAsync(head -> {
                        heads[player] = head;
                        chart.repaint();
                    }, SwingUtilities::invokeLater);
        }
    }

    /** Places the window at the right side of the screen, so that it covers the menu as little as possible. */
    private static void moveToRight(JFrame frame) {
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        frame.setLocation(Math.max(screen.x, screen.x + screen.width - frame.getWidth()),
                Math.max(screen.y, screen.y + (screen.height - frame.getHeight()) / 2));
    }

    /** Makes the drawing without opening a window. */
    Chart prepare(String[] names, double[] scores, int teamSize) {
        this.names = names;
        this.scores = scores;
        this.teamSize = teamSize;
        teams = new int[names.length];
        positions = TeamConnectivityDiagram.randomPositions(names.length, new Random());
        heads = new BufferedImage[names.length];
        chart = new Chart(DIAGRAM_WIDTH + SCORES_WIDTH, HEIGHT, this::draw);
        chart.setBackground(TeamConnectivityDiagram.BACKGROUND);
        return chart;
    }

    @Override
    public void update(int[] teams) {
        if (Arrays.equals(this.teams, teams)) return;
        this.teams = teams.clone();
        chart.repaint();
        if (paused >= MAX_PAUSE_MS || GraphicsEnvironment.isHeadless()) return;
        paused += PAUSE_MS;
        try {
            Thread.sleep(PAUSE_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Allows other windows in front of this one again. */
    public void releaseForeground() {
        if (GraphicsEnvironment.isHeadless()) return;
        SwingUtilities.invokeLater(() -> {
            if (frame == null) return;
            frame.setAlwaysOnTop(false);
            frame.setFocusableWindowState(true);
        });
    }

    /** Closes the window, if it is open. Java keeps running as long as there is a window. */
    public void close() {
        if (GraphicsEnvironment.isHeadless()) return;
        SwingUtilities.invokeLater(() -> {
            if (frame != null) frame.dispose();
        });
    }

    private void draw(Chart chart) {
        int[] shown = teams;
        TeamConnectivityDiagram.draw(chart, chart.getWidth() - SCORES_WIDTH, shown, names, heads, positions);

        int teamNumber = Arrays.stream(shown).max().orElse(0);
        double[] teamScores = TeamFunctions.getTeamScore(shown, scores, teamNumber, teamSize);
        double mean = StatMath.mean(scores);
        int x = chart.getWidth() - SCORES_WIDTH + 10;
        int y = 60;
        chart.graphics.setColor(Color.BLACK);
        chart.graphics.drawString("Average score per team", x, y);
        for (int team = 1; team <= teamNumber; team++) {
            y += 26;
            chart.graphics.setColor(TeamConnectivityDiagram.COLORS[(team - 1) % TeamConnectivityDiagram.COLORS.length]);
            chart.graphics.fillRect(x, y - 12, 16, 16);
            chart.graphics.setColor(Color.BLACK);
            chart.graphics.setStroke(new BasicStroke(1));
            chart.graphics.drawRect(x, y - 12, 16, 16);
            chart.graphics.drawString(TeamFunctions.teamColor(team) + ": " + StatMath.fixed(teamScores[team - 1], 0)
                    + " (" + StatMath.signed(teamScores[team - 1] - mean, 0) + ")", x + 26, y + 1);
        }
    }
}
