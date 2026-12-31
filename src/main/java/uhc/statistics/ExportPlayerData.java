package uhc.statistics;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.DoubleFunction;
import java.util.stream.Collectors;

/**
 * Writes the results per player to playerData.txt (exportPlayerData.m).
 */
public class ExportPlayerData {

    public static void main(String[] args) throws IOException {
        StatData.writeOutput("playerData.txt", lines(StatData.load(args)), " \n");
    }

    static List<String> lines(StatData data) {
        List<String> lines = new ArrayList<>();
        lines.add("// Format: Identifier, participation array, kills array, position array, winner array");
        for (int i = 1; i <= data.players.size(); i++) {
            StatPlayer player = data.player(i);
            lines.add(i + "," + array(player.participation, value -> value == 1 ? "true" : "false")
                    + "," + array(player.kills, value -> StatMath.fixed(value, 0))
                    + "," + array(player.position, value -> StatMath.fixed(value, 0))
                    + "," + array(player.winner, value -> value == 1 ? "true" : "false"));
        }
        return lines;
    }

    private static String array(double[] values, DoubleFunction<String> format) {
        return Arrays.stream(values).mapToObj(format).collect(Collectors.joining(",", "[", "]"));
    }
}
