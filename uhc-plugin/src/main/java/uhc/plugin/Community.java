package uhc.plugin;

import uhc.core.data.CommunityFiles;
import uhc.core.data.ControlPointLocation;
import uhc.core.data.PlayerData;
import uhc.core.data.Season;
import uhc.core.data.Settings;
import uhc.core.rules.TraitorSelector;
import uhc.core.rules.WorldSize;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/** The data of the community that the game uses. */
public record Community(CommunityFiles files, Settings settings, List<PlayerData> players, List<Double> seasons,
                        List<ControlPointLocation> controlPoints, List<String> quotes) {

    public static Community read(CommunityFiles files) throws IOException {
        final List<ControlPointLocation> controlPoints = files.readControlPoints();
        if (controlPoints.size() < 2) {
            throw new IOException("controlPoints.txt needs at least two locations.");
        }
        return new Community(files, files.readSettings(), files.readPlayers(),
                files.readSeasons().stream().map(Season::id).toList(), controlPoints, files.readQuotes());
    }

    public List<PlayerData> participants() {
        return players.stream().filter(PlayerData::participating).toList();
    }

    public WorldSize worldSize() {
        return WorldSize.forPlayers(participants().size());
    }

    public Optional<PlayerData> player(String name) {
        return players.stream().filter(player -> player.name().equalsIgnoreCase(name)).findFirst();
    }

    /** @return the first season in which a traitor of that season still has to wait. */
    public double firstWaitingSeason() {
        return TraitorSelector.firstWaitingSeason(seasons, settings.traitorWaitTime());
    }
}
