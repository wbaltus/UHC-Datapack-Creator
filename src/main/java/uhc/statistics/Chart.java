package uhc.statistics;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.function.Consumer;

/**
 * Minimal plotting: a panel with a drawing on it, and axes that convert data to pixels.
 */
public class Chart extends JPanel {

    public static final Color BLUE = new Color(0, 114, 189);

    private final Consumer<Chart> drawing;
    Graphics2D graphics;

    // Area and limits of the current axes
    private Rectangle area;
    private double xMin;
    private double xMax;
    private double yMin;
    private double yMax;

    public Chart(int width, int height, Consumer<Chart> drawing) {
        this.drawing = drawing;
        setPreferredSize(new Dimension(width, height));
        setBackground(Color.WHITE);
    }

    /** Opens the chart in a window. The program ends when all windows are closed. */
    public Chart show(String title) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame(title);
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.add(this);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        graphics = (Graphics2D) g.create();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawing.accept(this);
        graphics.dispose();
    }

    /** Sets the area of the axes in pixels, and the data limits. */
    void axes(Rectangle area, double xMin, double xMax, double yMin, double yMax) {
        this.area = area;
        this.xMin = xMin;
        this.xMax = xMax > xMin ? xMax : xMin + 1;
        this.yMin = yMin;
        this.yMax = yMax > yMin ? yMax : yMin + 1;
    }

    /** Uses the largest centered square, for drawings without visible axes. */
    void squareAxes(double min, double max) {
        squareAxes(min, max, getWidth());
    }

    /** Uses the largest centered square in the left part of the panel. */
    void squareAxes(double min, double max, int width) {
        int size = Math.min(width, getHeight());
        axes(new Rectangle((width - size) / 2, (getHeight() - size) / 2, size, size), min, max, min, max);
    }

    double x(double value) {
        return area.x + (value - xMin) / (xMax - xMin) * area.width;
    }

    double y(double value) {
        return area.y + area.height - (value - yMin) / (yMax - yMin) * area.height;
    }

    /** Draws the box, title, labels and horizontal grid with rounded values. */
    void frame(String title, String xLabel, String yLabel) {
        graphics.setStroke(new BasicStroke(1));
        double step = niceStep((yMax - yMin) / 8);
        for (double tick = Math.ceil(yMin / step) * step; tick <= yMax + step * 1e-6; tick += step) {
            graphics.setColor(new Color(225, 225, 225));
            graphics.draw(new Line2D.Double(area.x, y(tick), area.x + area.width, y(tick)));
            graphics.setColor(Color.BLACK);
            String label = StatMath.fixed(Math.rint(tick / step) * step, step < 1 ? 1 : 0);
            graphics.drawString(label, area.x - 6 - graphics.getFontMetrics().stringWidth(label), (int) y(tick) + 4);
        }
        graphics.setColor(Color.BLACK);
        graphics.draw(area);

        Font font = graphics.getFont();
        graphics.setFont(font.deriveFont(Font.BOLD));
        centered(title, area.x + area.width / 2.0, area.y - 10);
        centered(xLabel, area.x + area.width / 2.0, getHeight() - 8);
        graphics.rotate(-Math.PI / 2);
        centered(yLabel, -(area.y + area.height / 2.0), 16);
        graphics.rotate(Math.PI / 2);
        graphics.setFont(font);
    }

    private static double niceStep(double step) {
        double magnitude = Math.pow(10, Math.floor(Math.log10(step)));
        for (double factor : new double[]{1, 2, 5}) {
            if (step <= factor * magnitude) return factor * magnitude;
        }
        return 10 * magnitude;
    }

    void xTick(double value, String label) {
        graphics.setColor(Color.BLACK);
        graphics.draw(new Line2D.Double(x(value), area.y + area.height, x(value), area.y + area.height - 5));
        centered(label, x(value), area.y + area.height + 16);
    }

    /** Tick with a vertical label, for names. */
    void xTickVertical(double value, String label) {
        graphics.setColor(Color.BLACK);
        graphics.rotate(-Math.PI / 2);
        graphics.drawString(label, -(area.y + area.height + 6 + graphics.getFontMetrics().stringWidth(label)), (int) x(value) + 4);
        graphics.rotate(Math.PI / 2);
    }

    void centered(String text, double xPixel, double yPixel) {
        graphics.drawString(text, (float) (xPixel - graphics.getFontMetrics().stringWidth(text) / 2.0), (float) yPixel);
    }

    void line(double x1, double y1, double x2, double y2) {
        graphics.draw(new Line2D.Double(x(x1), y(y1), x(x2), y(y2)));
    }

    /** Draws the values at x = 1, 2, ..., with gaps for NaN. */
    void series(double[] values, Color color, float width) {
        Path2D path = new Path2D.Double();
        boolean connected = false;
        for (int i = 0; i < values.length; i++) {
            if (Double.isNaN(values[i])) {
                connected = false;
            } else if (connected) {
                path.lineTo(x(i + 1), y(values[i]));
            } else {
                path.moveTo(x(i + 1), y(values[i]));
                connected = true;
            }
        }
        graphics.setColor(color);
        graphics.setStroke(new BasicStroke(width));
        Shape clip = graphics.getClip();
        graphics.clip(area);
        graphics.draw(path);
        graphics.setClip(clip);
    }

    /** Draws a bar from 0 to the value. */
    void bar(double position, double value) {
        double top = Math.min(y(value), y(0));
        graphics.setColor(BLUE);
        graphics.fillRect((int) x(position - 0.4), (int) top, (int) (x(position + 0.4) - x(position - 0.4)), (int) Math.ceil(Math.abs(y(value) - y(0))));
    }

    void horizontalLine(double value, Color color, boolean dashed) {
        graphics.setColor(color);
        graphics.setStroke(dashed ? new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{6, 4}, 0) : new BasicStroke(1.5f));
        line(xMin, value, xMax, value);
    }
}
