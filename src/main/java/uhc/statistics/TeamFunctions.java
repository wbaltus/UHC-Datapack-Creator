package uhc.statistics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import uhc.arguments.entity.Entity;
import uhc.command.MinecraftCommand;
import uhc.command.commands.TeamCommand;
import uhc.game.team.TeamRegistry;

import static uhc.statistics.StatMath.fixed;
import static uhc.statistics.StatMath.signed;

/**
 * Functions to evaluate, import and display team compositions. A composition holds the team (from 1) of each player.
 */
public final class TeamFunctions {

    static final String[] TEAM_COLORS = {"Yellow", "Blue", "Red", "Purple", "Green", "Pink", "Black", "Orange", "Gray",
            "Aqua", "D.Red", "D.Blue", "D.Aqua", "D.Green", "D.Gray", "White"};

    private TeamFunctions() {
    }

    /** Settings of the team selection. The bounds are used by the algorithm, the tolerances to accept its result. */
    public static class Settings {
        int teamSize;
        double lowerBound;
        double upperBound;
        double lowerTolerance;
        double upperTolerance;
        int maxConnections;
        double noise;

        /** The normal settings for teams of this size. */
        public static Settings forTeamSize(int teamSize) {
            Settings settings = new Settings();
            settings.teamSize = teamSize;   // Number of players per team
            settings.lowerBound = 5;        // Maximum negative deviation of score median
            settings.upperBound = 5;        // Maximum positive deviation of score mean
            settings.lowerTolerance = settings.lowerBound + 5;  // Maximum allowed negative deviation
            settings.upperTolerance = settings.upperBound + 5;  // Maximum allowed positive deviation
            settings.maxConnections = 2;    // Maximum number of times players have played together
            settings.noise = 20;            // Additional score noise to account for inaccuracies
            return settings;
        }
    }

    /** A line of players.txt. */
    public record Participant(int index, String name, double rank) {
    }

    /** Average score per team, compensated for teams that are not of the desired size (getTeamScore.m). */
    public static double[] getTeamScore(int[] teams, double[] scores, int teamNumber, int teamSize) {
        double[] teamScore = new double[teamNumber];
        for (int team = 1; team <= teamNumber; team++) {
            int count = 0;
            double total = 0;
            double bestPlayer = 0;
            for (int i = 0; i < teams.length; i++) {
                if (teams[i] != team) continue;
                count++;
                total += scores[i];
                bestPlayer = Math.max(bestPlayer, scores[i]);
                // Extra players also add the score of a pseudo-teammate
                if (count > teamSize) total += Math.max(bestPlayer, 100);
            }
            teamScore[team - 1] = count > 0 ? total / Math.max(count, teamSize) : StatMath.mean(scores);
        }
        return teamScore;
    }

    /** Objective function: lowest when the teams are balanced (groupPlayers.m). */
    public static double groupPlayers(int[] teams, double[] scores, int teamNumber, int teamSize) {
        double total = 0;
        for (double score : getTeamScore(teams, scores, teamNumber, teamSize)) total += score * score;
        return total;
    }

    /** How often each pair of the given players was in a team together (createConnectivityAdjancencyMatrix.m). */
    public static int[][] createConnectivityAdjacencyMatrix(List<int[]> connections, int[] participants) {
        int[][] matrix = new int[participants.length][participants.length];
        for (int i = 0; i < participants.length; i++) {
            for (int j = 0; j < participants.length; j++) {
                for (int[] connection : connections) {
                    if (connection[0] == participants[i] && connection[1] == participants[j]
                            || connection[0] == participants[j] && connection[1] == participants[i]) {
                        matrix[i][j] = connection[2];
                    }
                }
            }
        }
        return matrix;
    }

    /**
     * Constraints of a composition, violated if larger than 0 (constrainTeams.m). In order: maximum size, minimum size,
     * maximum score and minimum score per team, connections per pair of players, small team without good player per team.
     */
    public static double[] constrainTeams(int[] teams, double[] scores, int teamNumber, int[][] adjacency, Settings settings) {
        int players = teams.length;
        double[] constraints = new double[5 * teamNumber + players * players];

        int[] size = new int[teamNumber];
        for (int team : teams) size[team - 1]++;
        double[] teamScore = getTeamScore(teams, scores, teamNumber, settings.teamSize);
        double maxScore = StatMath.mean(scores) + settings.upperBound;
        double minScore = StatMath.median(scores) - settings.lowerBound;
        int missingAllowed = settings.teamSize > 2 ? 1 : 0;     // Teams of 2 can't miss a player
        int connectionStart = 4 * teamNumber;
        int smallTeamStart = connectionStart + players * players;

        for (int i = 0; i < teamNumber; i++) {
            constraints[i] = size[i] - settings.teamSize - 1;   // One extra player is allowed
            constraints[teamNumber + i] = size[i] == 0 ? 0 : settings.teamSize - size[i] - missingAllowed;
            constraints[2 * teamNumber + i] = teamScore[i] - maxScore;
            constraints[3 * teamNumber + i] = minScore - teamScore[i];

            // As in MATLAB, this compares the number of participants instead of the size of the team. It therefore only
            // has an effect if there are fewer participants than players in a team.
            if (players < settings.teamSize) {
                boolean goodPlayer = false;
                for (int j = 0; j < players; j++) goodPlayer |= teams[j] == i + 1 && scores[j] >= 100;
                constraints[smallTeamStart + i] = goodPlayer ? 0 : 1;
            }
        }

        for (int i = 0; i < players; i++) {
            for (int j = 0; j < players; j++) {
                if (teams[i] == teams[j]) constraints[connectionStart + i * players + j] = adjacency[i][j] - settings.maxConnections;
            }
        }
        return constraints;
    }

    /** Renumbers the teams so that none of them is empty (eliminateEmptyTeams.m). */
    public static int[] eliminateEmptyTeams(int[] teams) {
        int[] used = Arrays.stream(teams).distinct().sorted().toArray();
        return Arrays.stream(teams).map(team -> Arrays.binarySearch(used, team) + 1).toArray();
    }

    /** Lists the teams, with the most times each player has played with a teammate (displayResults.m). */
    public static String displayResults(int[] teams, int[] participants, String[] names, double[] scores, StatData data, int teamSize) {
        int teamNumber = Arrays.stream(teams).max().orElse(0);
        double[] teamScore = getTeamScore(teams, scores, teamNumber, teamSize);
        int[][] adjacency = createConnectivityAdjacencyMatrix(data.connections, participants);
        StringBuilder text = new StringBuilder();
        for (int team = 1; team <= teamNumber; team++) {
            List<String> members = new ArrayList<>();
            for (int i = 0; i < teams.length; i++) {
                if (teams[i] != team) continue;
                int mostConnections = 0;
                for (int j = 0; j < teams.length; j++) {
                    if (teams[j] == team) mostConnections = Math.max(mostConnections, adjacency[i][j]);
                }
                members.add(names[i] + " {" + mostConnections + "}");
            }
            double score = teamScore[team - 1];
            text.append(String.format("Team %7s: %s Team score: %s (%s)\n", teamColor(team), String.join(", ", members),
                    fixed(score, 0), signed(score - StatMath.mean(scores), 0)));
        }
        return text.toString();
    }

    static String teamColor(int team) {
        return team <= TEAM_COLORS.length ? TEAM_COLORS[team - 1] : Integer.toString(team);
    }

    /** Reads the players that are participating (importPlayers.m). */
    public static List<Participant> importPlayers(Path file) throws IOException {
        List<Participant> participants = new ArrayList<>();
        for (String line : Files.readAllLines(file)) {
            String[] split = line.split(",");
            if (split.length >= 5 && Boolean.parseBoolean(split[4].trim())) {
                participants.add(new Participant(Integer.parseInt(split[0].trim()), split[1], Double.parseDouble(split[2])));
            }
        }
        return participants;
    }

    /** Reads the player indices of the pre-assigned teams, one team per line (importTeams.m). */
    public static List<int[]> importTeams(Path file) throws IOException {
        List<int[]> teams = new ArrayList<>();
        for (String line : Files.readAllLines(file)) {
            if (!line.isBlank()) {
                teams.add(Arrays.stream(line.split(",")).map(String::trim).filter(value -> !value.isEmpty()).mapToInt(Integer::parseInt).toArray());
            }
        }
        return teams;
    }

    /**
     * @param team the number of the team, from 1.
     * @return the command that adds a player to the team in the datapack.
     */
    static MinecraftCommand joinCommand(int team, String player) {
        if (team > TeamRegistry.ALL.size()) {
            throw new IllegalArgumentException("There are more teams than the " + TeamRegistry.ALL.size() + " of the datapack. Use larger teams.");
        }
        return TeamCommand.join(TeamRegistry.ALL.get(team - 1)).members(Entity.ofName(player));
    }
}
