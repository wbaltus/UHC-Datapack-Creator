package uhc.statistics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;

/**
 * Numeric and number formatting helpers that behave like their MATLAB counterparts. NaN marks missing data.
 */
public final class StatMath {

    private StatMath() {
    }

    public static double sum(double[] values) {
        double total = 0;
        for (double value : values) total += value;
        return total;
    }

    public static double mean(double[] values) {
        return sum(values) / values.length;
    }

    public static double median(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        int middle = sorted.length / 2;
        return sorted.length % 2 == 1 ? sorted[middle] : (sorted[middle - 1] + sorted[middle]) / 2;
    }

    public static double[] withoutNaN(double[] values) {
        return Arrays.stream(values).filter(value -> !Double.isNaN(value)).toArray();
    }

    /** Maximum of the values that are not NaN, or NaN if there are none. */
    public static double max(double[] values) {
        return Arrays.stream(withoutNaN(values)).max().orElse(Double.NaN);
    }

    /** Minimum of the values that are not NaN, or NaN if there are none. */
    public static double min(double[] values) {
        return Arrays.stream(withoutNaN(values)).min().orElse(Double.NaN);
    }

    /** Quantile as used by MATLAB's boxplot: sorted value i (1-based) is the (i - 0.5) / n quantile. */
    public static double quantile(double[] sorted, double fraction) {
        double position = fraction * sorted.length - 0.5;
        if (position <= 0) return sorted[0];
        if (position >= sorted.length - 1) return sorted[sorted.length - 1];
        int lower = (int) position;
        return sorted[lower] + (position - lower) * (sorted[lower + 1] - sorted[lower]);
    }

    /** Formats like C's "%.nf". String.format rounds ties differently. */
    public static String fixed(double value, int decimals) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return Double.toString(value);
        String text = new BigDecimal(value).setScale(decimals, RoundingMode.HALF_EVEN).toPlainString();
        return value < 0 && !text.startsWith("-") ? "-" + text : text;
    }

    /** Formats like C's "%+.nf". */
    public static String signed(double value, int decimals) {
        String text = fixed(value, decimals);
        return text.startsWith("-") || Double.isNaN(value) ? text : "+" + text;
    }

    /** Converts a positive integer to its ordinal, e.g. 1st or 22nd (iptnum2ordinal.m). */
    public static String ordinal(int number) {
        int lastTwo = number % 100;
        if (lastTwo >= 11 && lastTwo <= 13) return number + "th";
        return switch (number % 10) {
            case 1 -> number + "st";
            case 2 -> number + "nd";
            case 3 -> number + "rd";
            default -> number + "th";
        };
    }
}
