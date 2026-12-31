package uhc.team;

import uhc.game.player.PlayerData;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A team that is made by the {@link TeamGenerator}.
 */
public final class GeneratedTeam {

    /** Extra rank for a team with more players than the others. */
    private static final int EXTRA_MEMBER_POINTS = 30;

    private final List<PlayerData> players;
    private final int teamSize;
    private final List<PlayerConnection> allConnections;

    /**
     * @param players        the players on the team.
     * @param teamSize       the normal number of players on a team.
     * @param allConnections the connections between all players.
     */
    public GeneratedTeam(List<PlayerData> players, int teamSize, List<PlayerConnection> allConnections) {
        this.players = new ArrayList<>(players);
        this.teamSize = teamSize;
        this.allConnections = allConnections;
    }

    public List<PlayerData> getPlayers() {
        return List.copyOf(players);
    }

    public void addPlayer(PlayerData player) {
        players.add(player);
    }

    /** @return the sum of the ranks, with extra points if the team has an extra player. */
    public int getTotalRank() {
        int total = 0;
        for (PlayerData player : players) {
            total += player.getRank();
        }
        return players.size() > teamSize ? total + EXTRA_MEMBER_POINTS : total;
    }

    /** @return the connections between the players on this team, also when they never played together. */
    public List<PlayerConnection> getConnections() {
        final List<PlayerConnection> result = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            for (int j = i + 1; j < players.size(); j++) {
                result.add(findConnection(players.get(i), players.get(j)));
            }
        }
        return result;
    }

    /** @return the ranks and players, with for every player how often they played with a teammate. */
    public String describe(int averageRank) {
        final int difference = getTotalRank() - averageRank;
        final List<PlayerConnection> connections = getConnections();
        final String names = players.stream()
                .map(player -> player.getName() + "{" + mostTimesTogether(player, connections) + "}")
                .collect(Collectors.joining(", "));
        return "[" + getTotalRank() + "] " + (difference > 0 ? "+" : "") + difference + " " + names;
    }

    private PlayerConnection findConnection(PlayerData first, PlayerData second) {
        return allConnections.stream()
                .filter(connection -> connection.isBetween(first, second))
                .findFirst()
                .orElseGet(() -> new PlayerConnection(first, second, List.of()));
    }

    private static int mostTimesTogether(PlayerData player, List<PlayerConnection> connections) {
        return connections.stream()
                .filter(connection -> connection.contains(player))
                .mapToInt(PlayerConnection::getTimesPlayedTogether)
                .max()
                .orElse(0);
    }
}
