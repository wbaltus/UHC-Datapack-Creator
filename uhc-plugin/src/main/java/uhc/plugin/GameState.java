package uhc.plugin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import uhc.core.data.ControlPointLocation;
import uhc.core.rules.ControlPoints;
import uhc.core.rules.Match;
import uhc.core.rules.RespawnRules;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Everything about a match that Minecraft does not save itself. Scores are saved with the world. After a crash, the world and the
 * players can be some minutes older than this state. That is why it also has the teams, and who is alive.
 */
public final class GameState {

    /**
     * A living player that lost the connection.
     *
     * @param since the tick of the match in which their time to come back started. After a restart, they get the full time again.
     * @param left the tick in which they left.
     * @param belongings what they had, or {@code null} if the server crashed while they were online.
     */
    public record Offline(String name, long since, long left, Belongings belongings) {}

    /** The fence below the head of a dead player. */
    public record HeadPlace(String world, int x, int y, int z) {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public Match match = new Match();
    public ControlPoints controlPoints = new ControlPoints();
    public RespawnRules respawn = new RespawnRules();
    /** The two places that are used in this match. */
    public List<ControlPointLocation> locations = new ArrayList<>();
    /** The names of the traitors. */
    public Map<UUID, String> traitors = new LinkedHashMap<>();
    /** The last perk that each player received. */
    public Map<UUID, Integer> perks = new LinkedHashMap<>();
    /** Players that died and come back, with the tick in which that happens. */
    public Map<UUID, Long> respawning = new LinkedHashMap<>();
    /** Players that died and do not come back, or that retired. */
    public Set<UUID> dead = new HashSet<>();
    /** Retired players whose items are on the ground. Minecraft still has those items in their inventory. */
    public Set<UUID> dropped = new HashSet<>();
    public List<HeadPlace> heads = new ArrayList<>();
    public Map<UUID, Offline> offline = new LinkedHashMap<>();
    /** The living players when the state was saved. */
    public Map<UUID, String> living = new LinkedHashMap<>();
    /** The names of the players on each team, in team order. */
    public List<List<String>> teams = new ArrayList<>();
    /** Players that died during the predictions. */
    public Set<UUID> predictedLosers = new HashSet<>();
    public String ironMan;
    /** The tick of the victory. Players who leave after it do not retire. */
    public long victoryAt = Long.MAX_VALUE;

    public void save(Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        // An interrupted save never damages the previous one
        final Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temporary, GSON.toJson(this));
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** Reads a saved match. Everybody who was alive counts as offline until they join again. */
    public static GameState load(Path file) throws IOException {
        final GameState state;
        try {
            state = GSON.fromJson(Files.readString(file), GameState.class);
        } catch (JsonParseException e) {
            throw new IOException(file + " cannot be read.", e);
        }
        if (state == null) {
            throw new IOException(file + " is empty.");
        }
        final long now = state.match.ticks();
        state.living.forEach((id, name) -> state.offline.merge(id, new Offline(name, now, now, null),
                (old, other) -> new Offline(name, now, old.left(), old.belongings())));
        return state;
    }
}
