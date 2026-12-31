package uhc.statistics;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes the seasons to seasonData.txt (exportSeasonData.m).
 */
public class ExportSeasonData {

    public static void main(String[] args) throws IOException {
        StatData.writeOutput("seasonData.txt", lines(StatData.load(args)), " \n");
    }

    static List<String> lines(StatData data) {
        List<String> lines = new ArrayList<>();
        lines.add("// Format: Identifier, number of players, year, month, day");
        for (StatSeason season : data.seasons) {
            lines.add(season.name().toLowerCase() + "," + season.players() + "," + season.date().format(DateTimeFormatter.ofPattern("yyyy,MM,dd")));
        }
        return lines;
    }
}
