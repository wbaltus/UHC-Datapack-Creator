package uhc.game;

import uhc.arguments.block.BlockPos;
import uhc.data.files.CommunityFiles;
import uhc.data.files.UhcData;
import uhc.game.care_packages.CarePackageConfig;
import uhc.game.control_points.ControlPointRegistry;
import uhc.game.player.PlayerRegistry;
import uhc.game.season.Season;
import uhc.game.world.WorldData;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Everything that is specific to the UHC that is being generated.
 * <p>{@link #load(CommunityMode)} reads the data of a community and fills the registries. After that,
 * the functions can use {@link #current()}.</p>
 */
public final class GameSession {

    private static GameSession current;

    private final CommunityMode mode;
    private final UhcData data;
    private final List<Season> seasons;
    private final List<String> quotes;
    private final CarePackageConfig carePackages;

    private GameSession(CommunityMode mode, UhcData data, List<Season> seasons, List<String> quotes, CarePackageConfig carePackages) {
        this.mode = mode;
        this.data = data;
        this.seasons = List.copyOf(seasons);
        this.quotes = List.copyOf(quotes);
        this.carePackages = carePackages;
    }

    /**
     * Reads the data files of a community and makes it the current session.
     *
     * @param mode the community to load.
     * @return the loaded session.
     * @throws IOException if a data file cannot be read.
     */
    public static GameSession load(CommunityMode mode) throws IOException {
        Objects.requireNonNull(mode, "Session Error: CommunityMode cannot be null.");
        final CommunityFiles files = new CommunityFiles(mode);

        final UhcData data = files.readUhcData();
        final List<Season> seasons = files.readSeasons();
        final List<String> quotes = files.readQuotes();

        PlayerRegistry.load(files.readPlayers());
        final int players = PlayerRegistry.getParticipating().size();
        WorldData.calculateWorldSize(players);

        if (GameOptions.CONTROL_POINTS) {
            ControlPointRegistry.load(files.readControlPoints());
        }

        current = new GameSession(mode, data, seasons, quotes, CarePackageConfig.forPlayers(players));
        return current;
    }

    /** @return the session that was loaded last. */
    public static GameSession current() {
        if (current == null) {
            throw new IllegalStateException("Session Error: No data has been loaded yet.");
        }
        return current;
    }

    public CommunityMode getMode() { return mode; }

    /** @return the number of the season, for example "62". */
    public String getUhcNumber() { return data.uhcNumber(); }

    public String getCommunityName() { return data.communityName(); }

    /** @return the place where players gather before the game starts. */
    public BlockPos getStartPosition() { return data.startPosition(); }

    public int getMinTraitorRank() { return data.minTraitorRank(); }

    /** @return the number of seasons in which somebody cannot become a traitor again. */
    public int getTraitorWaitTime() { return data.traitorWaitTime(); }

    public List<String> getQuotes() { return quotes; }

    public CarePackageConfig getCarePackages() { return carePackages; }

    /**
     * @return the first of the last seasons in which a traitor has to wait before becoming one again.
     */
    public double getFirstWaitingSeason() {
        final List<Double> ids = seasons.stream().map(Season::id).sorted(Comparator.naturalOrder()).toList();
        return ids.get(ids.size() - getTraitorWaitTime());
    }
}
