package uhc.team;

import uhc.game.player.PlayerData;

import java.util.ArrayList;
import java.util.List;

/**
 * The seasons in which two players were on the same team.
 */
public final class PlayerConnection {

    private final PlayerData player1;
    private final PlayerData player2;
    private final List<Double> seasons;

    public PlayerConnection(PlayerData player1, PlayerData player2, List<Double> seasons) {
        this.player1 = player1;
        this.player2 = player2;
        this.seasons = new ArrayList<>(seasons);
    }

    /** @return a copy of this connection with an extra season. */
    public PlayerConnection withSeason(double season) {
        final PlayerConnection result = new PlayerConnection(player1, player2, seasons);
        if (!result.seasons.contains(season)) {
            result.seasons.add(season);
        }
        return result;
    }

    public PlayerData getPlayer1() { return player1; }
    public PlayerData getPlayer2() { return player2; }
    public List<Double> getSeasons() { return List.copyOf(seasons); }
    public int getTimesPlayedTogether() { return seasons.size(); }

    /** @return whether the player is one of the two players. */
    public boolean contains(PlayerData player) {
        return player1.getId().equals(player.getId()) || player2.getId().equals(player.getId());
    }

    /** @return whether this is the connection between these two players, in any order. */
    public boolean isBetween(PlayerData first, PlayerData second) {
        return !first.getId().equals(second.getId()) && contains(first) && contains(second);
    }
}
