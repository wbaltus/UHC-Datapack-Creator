package uhc.tools;

import java.util.ArrayList;
import java.util.List;

/**
 * Writes how often players were in a team together to playerConnections.txt (exportPlayerConnectivityData.m).
 */
public class ExportPlayerConnectivityData {

    static List<String> lines(StatData data) {
        List<String> lines = new ArrayList<>(List.of(
                "// The first column indicates the first player.",
                "// The second column indicates which player they are connected to.",
                "// The third column indicates how many times they played together.",
                "// Player indices are given below."));
        for (int i = 1; i <= data.players.size(); i++) lines.add("// " + i + " " + data.player(i).name);
        for (int[] connection : data.connections) lines.add(connection[0] + "," + connection[1] + "," + connection[2]);
        return lines;
    }
}
