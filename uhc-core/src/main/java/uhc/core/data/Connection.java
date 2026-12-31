package uhc.core.data;

import java.util.List;
import java.util.stream.Collectors;

/** The seasons in which two players were on the same team. */
public record Connection(int player1, int player2, List<Double> seasons) {

    public Connection {
        seasons = List.copyOf(seasons);
    }

    /** @return the line for {@code playerConnections.txt}. */
    public String format() {
        return player1 + "," + player2 + ",["
                + seasons.stream().map(Connection::format).collect(Collectors.joining(",")) + "]";
    }

    /** Writes whole seasons without decimals, for example 62 and 45.1. */
    private static String format(double season) {
        return season == Math.rint(season) ? String.valueOf((long) season) : String.valueOf(season);
    }
}
