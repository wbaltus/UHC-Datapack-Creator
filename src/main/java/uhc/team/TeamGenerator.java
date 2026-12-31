package uhc.team;

import uhc.data.files.CommunityFiles;
import uhc.data.files.CommunityFiles.ConnectionLine;
import uhc.game.GameSession;
import uhc.game.player.PlayerData;
import uhc.game.player.PlayerRegistry;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Scanner;

/**
 * Divides the players into teams with about the same rank, and avoids players that often played together.
 */
public final class TeamGenerator {

    /** The number of times a better composition is searched. */
    private static final int RUNS = 1500;
    private static final int ITERATIONS_PER_RUN = 2000;

    /** The number of extra compositions to choose from. */
    private static final int ALTERNATIVES = 5;
    private static final int ITERATIONS_PER_ALTERNATIVE_RUN = ITERATIONS_PER_RUN / 10;

    /** The difference in rank between a player and the ideal teammate that is allowed at first. */
    private static final int RANK_MARGIN = 20;

    /** The extra difference in rank after which players can also be on a team with those they played with most. */
    private static final int MAX_MARGIN_INCREASE = 9;

    private final GameSession session;
    private final CommunityFiles files;

    private final List<PlayerData> players;
    private final List<PlayerConnection> connections;
    private final List<GeneratedTeam> preAssignedTeams;
    private final int totalPlayers;
    private final int teamSize;
    private final int averageRank;

    /** Loads the players and their connections. */
    public TeamGenerator(GameSession session) throws IOException {
        this.session = session;
        this.files = new CommunityFiles(session.getMode());

        this.players = new ArrayList<>(PlayerRegistry.getParticipating());
        this.totalPlayers = players.size();
        this.connections = readConnections();

        final List<List<PlayerData>> preAssigned = readPreAssignedTeams();
        preAssigned.forEach(players::removeAll);
        if (players.isEmpty()) {
            throw new IOException("Team Error: There are no players to divide into teams.");
        }
        this.teamSize = determineTeamSize(players.size(), !preAssigned.isEmpty());
        this.averageRank = players.stream().mapToInt(PlayerData::getRank).sum() / players.size();
        this.preAssignedTeams = preAssigned.stream()
                .map(team -> new GeneratedTeam(team, teamSize, connections))
                .toList();
    }

    /** Lets the user choose between several compositions. */
    public List<GeneratedTeam> runInteractive(Scanner scanner) throws IOException {
        final List<List<GeneratedTeam>> compositions = new ArrayList<>();
        compositions.add(generate(RANK_MARGIN, ITERATIONS_PER_RUN));
        for (int i = 0; i < ALTERNATIVES; i++) {
            compositions.add(generate(RANK_MARGIN + i * 3, ITERATIONS_PER_ALTERNATIVE_RUN));
        }

        final List<GeneratedTeam> chosen = choose(compositions, scanner);
        System.out.println("Should playerconnections be updated in official files? (y/n)");
        saveConnections(chosen, scanner.nextLine().trim().equals("y"));
        return chosen;
    }

    /** Uses the first composition without asking anything. */
    public List<GeneratedTeam> runAutomatic(boolean updateOfficialFiles) throws IOException {
        final List<GeneratedTeam> teams = generate(RANK_MARGIN, ITERATIONS_PER_RUN);
        saveConnections(teams, updateOfficialFiles);
        return teams;
    }

    private List<GeneratedTeam> choose(List<List<GeneratedTeam>> compositions, Scanner scanner) {
        while (true) {
            System.out.println("Choose a team composition. [num]");
            final String input = scanner.nextLine().trim();
            try {
                final int number = Integer.parseInt(input);
                if (number >= 1 && number <= compositions.size()) {
                    final List<GeneratedTeam> chosen = compositions.get(number - 1);
                    System.out.println("Teams chosen: " + number);
                    display(chosen, "");
                    return chosen;
                }
            } catch (NumberFormatException ignored) {
                // The message below also applies to texts.
            }
            System.out.println("Choose a number from 1 to " + compositions.size() + ".");
        }
    }

    private static int determineTeamSize(int players, boolean hasPreAssignedTeams) {
        if (hasPreAssignedTeams) return 2;
        if (players % 4 == 0 && players >= 16) return 4;
        if (players % 3 == 0) return 3;
        if (players % 2 == 0) return 2;
        return players % 3 == 1 ? 3 : 2;
    }

    // ---- Files ----

    private List<PlayerConnection> readConnections() throws IOException {
        final List<PlayerConnection> result = new ArrayList<>();
        for (ConnectionLine line : files.readPlayerConnections()) {
            final Optional<PlayerData> player1 = findPlayer(line.player1());
            final Optional<PlayerData> player2 = findPlayer(line.player2());
            if (player1.isPresent() && player2.isPresent()) {
                result.add(new PlayerConnection(player1.get(), player2.get(), line.seasons()));
            }
        }
        return result;
    }

    private List<List<PlayerData>> readPreAssignedTeams() throws IOException {
        final List<List<PlayerData>> result = new ArrayList<>();
        for (List<Integer> ids : files.readPreAssignedTeams()) {
            final List<PlayerData> team = new ArrayList<>();
            for (int id : ids) {
                team.add(findPlayer(id).orElseThrow(() -> new IOException(
                        "Team Error: Player " + id + " has a pre-assigned team, but does not participate.")));
            }
            result.add(team);
        }
        return result;
    }

    private Optional<PlayerData> findPlayer(int id) {
        return PlayerRegistry.getParticipating().stream().filter(player -> player.getId() == id).findFirst();
    }

    private void saveConnections(List<GeneratedTeam> teams, boolean official) throws IOException {
        final double season = Double.parseDouble(session.getUhcNumber());
        final List<ConnectionLine> lines = new ArrayList<>();
        for (GeneratedTeam team : teams) {
            for (PlayerConnection connection : team.getConnections()) {
                final PlayerConnection updated = connection.withSeason(season);
                lines.add(new ConnectionLine(updated.getPlayer1().getId(), updated.getPlayer2().getId(), updated.getSeasons()));
            }
        }
        files.updatePlayerConnections(lines, official);
    }

    // ---- Dividing the players ----

    private List<GeneratedTeam> generate(int rankMargin, int iterationsPerRun) {
        final int iterations = (RUNS + 1) * iterationsPerRun;
        List<GeneratedTeam> best = generateFairTeams(rankMargin);
        for (int i = 0; i < iterations; i++) {
            final List<GeneratedTeam> candidate = generateFairTeams(rankMargin);
            if (isFairer(candidate, best)) {
                best = candidate;
            }
        }
        best.addAll(preAssignedTeams);
        display(best, String.format(Locale.GERMANY, "%,d iterations checked.", iterations));
        return best;
    }

    /** Compares the teams from high to low rank. At the first clear difference, the next team has to be lower. */
    private static boolean isFairer(List<GeneratedTeam> candidate, List<GeneratedTeam> best) {
        final int margin = 1;
        final List<Integer> candidateRanks = ranksHighToLow(candidate);
        final List<Integer> bestRanks = ranksHighToLow(best);
        for (int i = 0; i < candidateRanks.size(); i++) {
            if (Math.abs(candidateRanks.get(i) - bestRanks.get(i)) > margin) {
                return i + 1 < candidateRanks.size() && candidateRanks.get(i + 1) < bestRanks.get(i + 1);
            }
        }
        return false;
    }

    private static List<Integer> ranksHighToLow(List<GeneratedTeam> teams) {
        return teams.stream().map(GeneratedTeam::getTotalRank).sorted(Comparator.reverseOrder()).toList();
    }

    private List<GeneratedTeam> generateFairTeams(int rankMargin) {
        final List<GeneratedTeam> teams = new ArrayList<>();
        final List<PlayerData> available = new ArrayList<>(players);
        available.sort(Comparator.comparing(PlayerData::getRank).reversed());

        final int teamAmount = Math.max(1, players.size() / teamSize);
        for (int i = 0; i < teamAmount; i++) {
            final List<PlayerData> team = new ArrayList<>();
            team.add(available.remove(0));
            while (team.size() < teamSize && !available.isEmpty()) {
                final PlayerData teammate = findTeammate(available, team, rankMargin);
                available.remove(teammate);
                team.add(teammate);
            }
            teams.add(new GeneratedTeam(team, teamSize, connections));
        }

        // The best remaining players join the teams with the lowest rank.
        teams.sort(Comparator.comparing(GeneratedTeam::getTotalRank));
        for (int i = 0; !available.isEmpty(); i++) {
            teams.get(i % teams.size()).addPlayer(available.remove(0));
        }
        return teams;
    }

    /** Finds a random player that gives the team an average rank, and that did not play too often with the team. */
    private PlayerData findTeammate(List<PlayerData> available, List<PlayerData> team, int rankMargin) {
        final List<PlayerData> candidates = new ArrayList<>(available);
        Collections.shuffle(candidates);

        final int teamRank = team.stream().mapToInt(PlayerData::getRank).sum();
        final int idealRank = Math.max(0, averageRank * teamSize - teamRank);

        int timesPlayedMargin = 0;
        for (int margin = rankMargin; ; margin++) {
            for (PlayerData candidate : candidates) {
                if (Math.abs(candidate.getRank() - idealRank) <= margin && !playedTooOften(candidate, team, timesPlayedMargin)) {
                    return candidate;
                }
            }
            if (margin > rankMargin + MAX_MARGIN_INCREASE) {
                timesPlayedMargin++;
            }
        }
    }

    private boolean playedTooOften(PlayerData candidate, List<PlayerData> team, int timesPlayedMargin) {
        int lowest = Integer.MAX_VALUE;
        int highest = 0;
        for (PlayerConnection connection : connections) {
            if (connection.contains(candidate)) {
                lowest = Math.min(lowest, connection.getTimesPlayedTogether());
                highest = Math.max(highest, connection.getTimesPlayedTogether());
            }
        }
        if (lowest >= highest) {
            return false;
        }
        for (PlayerConnection connection : connections) {
            if (connection.getTimesPlayedTogether() == highest + timesPlayedMargin
                    && team.stream().anyMatch(player -> connection.isBetween(player, candidate))) {
                return true;
            }
        }
        return false;
    }

    private void display(List<GeneratedTeam> teams, String suffix) {
        final int average = teams.stream().mapToInt(GeneratedTeam::getTotalRank).sum() / teams.size();
        System.out.println("Average rank for teams: " + average + " With a total of " + totalPlayers + " players. " + suffix);
        teams.forEach(team -> System.out.println(team.describe(average)));
        System.out.println();
    }
}
