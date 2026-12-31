package uhc.game.player;

import java.util.List;
import java.util.Objects;

/**
 * The players of the current community, as stored in {@code players.txt}.
 */
public final class PlayerRegistry {

    private static List<PlayerData> players;

    private PlayerRegistry() {}

    /** Replaces the players by those of another community. */
    public static void load(List<PlayerData> roster) {
        Objects.requireNonNull(roster, "Player Registry Error: The roster cannot be null.");
        players = List.copyOf(roster);
    }

    /** @return all known players, also those that do not participate. */
    public static List<PlayerData> getAll() {
        if (players == null) {
            throw new IllegalStateException("Player Registry Error: The players have not been loaded yet.");
        }
        return players;
    }

    /** @return the players that participate in this season. */
    public static List<PlayerData> getParticipating() {
        return getAll().stream().filter(PlayerData::isParticipating).toList();
    }
}
