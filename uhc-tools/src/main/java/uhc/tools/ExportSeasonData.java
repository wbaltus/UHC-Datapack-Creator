package uhc.tools;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes the seasons to seasonData.txt (exportSeasonData.m).
 */
public class ExportSeasonData {

    static List<String> lines(StatData data) {
        List<String> lines = new ArrayList<>();
        lines.add("// Format: Identifier, number of players, year, month, day");
        for (StatSeason season : data.seasons) {
            lines.add(season.name().toLowerCase() + "," + season.players() + "," + season.date().format(DateTimeFormatter.ofPattern("yyyy,MM,dd")));
        }
        return lines;
    }
}
