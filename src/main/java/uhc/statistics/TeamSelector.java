package uhc.statistics;

import uhc.command.MinecraftCommand;
import uhc.statistics.TeamSelect.Candidate;
import uhc.statistics.TeamSelect.SelectedTeam;
import uhc.statistics.TeamSelect.Selection;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static uhc.statistics.StatMath.fixed;
import static uhc.statistics.StatMath.signed;

/**
 * First version of the team selector, for teams of 2 or 3 players (TeamSelector.m). See TeamSelectorV2 for larger teams.
 */
public class TeamSelector {

    private static final int MAX_ATTEMPTS = 100;

    public static void main(String[] args) throws IOException {
        StatData data = StatData.load("DataS44");

        // Players that are participating
        int[] participants = {1, 2, 17, 24, 25, 28, 33, 34, 40, 41, 42, 43, 44, 45, 46};
        // New players with an estimate of their rank
        String[] newPlayers = {"JustMaxyy"};
        double[] estimatedRank = {60};

        Selection selection = new Selection(
                1,                  // Allowed deviation from the mean score
                1000,               // Maximum number of loops before the deviation is increased
                0,                  // Accept any team if the minimum score drops to this value
                2,                  // Amount of players in one team
                new int[]{2, 6},    // Threshold of how many times players in a team can have teamed up
                60);                // Score noise
        double scoreTolerance = 60; // Tolerance of the final team scores

        List<Candidate> players = new ArrayList<>();
        for (int index : participants) {
            StatPlayer player = data.player(index);
            players.add(new Candidate(players.size(), player.name, player.rank, (int) StatMath.sum(player.participation)));
        }
        for (int i = 0; i < newPlayers.length; i++) players.add(new Candidate(players.size(), newPlayers[i], estimatedRank[i], 0));

        // New players have not played with anyone
        int[] indices = new int[players.size()];
        System.arraycopy(participants, 0, indices, 0, participants.length);
        int[][] timesTogether = TeamFunctions.createConnectivityAdjacencyMatrix(data.connections, indices);

        double meanScore = players.stream().mapToDouble(Candidate::rank).filter(rank -> !Double.isNaN(rank)).sum() / players.size();
        List<SelectedTeam> teams = selectWithinTolerance(players, timesTogether, selection, meanScore, scoreTolerance);

        System.out.println("The mean score of all players is " + fixed(meanScore, 0) + ".");
        List<MinecraftCommand> commands = new ArrayList<>();
        for (int i = 0; i < teams.size(); i++) {
            SelectedTeam team = teams.get(i);
            List<String> names = team.players().stream().map(Candidate::name).toList();
            System.out.printf("Team %7s\tconsists of %s and %s. Their weighted team score is %s (%s)%n", TeamFunctions.teamColor(i + 1),
                    String.join(", ", names.subList(0, names.size() - 1)), names.get(names.size() - 1),
                    fixed(team.score(), 0), signed(team.score() - meanScore, 0));
            for (String name : names) commands.add(TeamFunctions.joinCommand(i + 1, name));
        }
        StatData.writeOutput("random_teams.mcfunction", commands.stream().map(MinecraftCommand::generate).toList(), " \n");
    }

    private static List<SelectedTeam> selectWithinTolerance(List<Candidate> players, int[][] timesTogether, Selection selection,
                                                            double meanScore, double tolerance) {
        Random random = new Random();
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            List<SelectedTeam> teams = TeamSelect.teamSelect(players, timesTogether, selection, random);
            if (teams.stream().allMatch(team -> Math.abs(team.score() - meanScore) <= tolerance)) return teams;
        }
        throw new IllegalStateException("Teams could not be generated within the constraints, please increase the score tolerance.");
    }
}
