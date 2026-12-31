package uhc.statistics;

import uhc.statistics.TeamFunctions.Participant;
import uhc.statistics.TeamFunctions.Settings;

import java.io.IOException;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.Scanner;
import java.util.stream.IntStream;

/**
 * Creates balanced teams of players that have not played together often (teamSelector_v2.m).
 * Uses players.txt and preAssignedTeams.txt, and writes random_teams.mcfunction.
 */
public class TeamSelectorV2 {

    private static final boolean PLOT_RESULTS = true;
    private static final boolean VERBOSE = false;
    /** Seasons of this many years ago no longer count as experience. */
    private static final int EXPIRATION_YEARS = 4;
    private static final double SIZE_PRIORITY = 1e6;

    private final StatData data;
    private final Settings settings;
    private final Random random;

    TeamSelectorV2(StatData data, Settings settings, Random random) {
        this.data = data;
        this.settings = settings;
        this.random = random;
    }

    /** Players with their (noisy) score, and optionally the team they are in. */
    static class Pool {
        final List<Integer> indices = new ArrayList<>();
        final List<String> names = new ArrayList<>();
        final List<Double> scores = new ArrayList<>();
        final List<Integer> teams = new ArrayList<>();

        void add(int index, String name, double score, int team) {
            indices.add(index);
            names.add(name);
            scores.add(score);
            teams.add(team);
        }

        int[] indexArray() {
            return indices.stream().mapToInt(Integer::intValue).toArray();
        }

        double[] scoreArray() {
            return scores.stream().mapToDouble(Double::doubleValue).toArray();
        }

        String[] nameArray() {
            return names.toArray(new String[0]);
        }

        int[] teamArray() {
            return teams.stream().mapToInt(Integer::intValue).toArray();
        }
    }

    public static void main(String[] args) throws IOException {
        Settings settings = new Settings();
        settings.teamSize = 7;          // Number of players per team
        settings.lowerBound = 5;        // Maximum negative deviation of score median
        settings.upperBound = 5;        // Maximum positive deviation of score mean
        settings.lowerTolerance = settings.lowerBound + 5;  // Maximum allowed negative deviation
        settings.upperTolerance = settings.upperBound + 5;  // Maximum allowed positive deviation
        settings.maxConnections = 2;    // Maximum number of times players have played together
        settings.noise = 20;            // Additional score noise to account for inaccuracies

        new TeamSelectorV2(StatData.load(args), settings, new Random()).run();
    }

    private void run() throws IOException {
        List<Participant> participants = TeamFunctions.importPlayers(StatData.COMMUNITY_FOLDER.resolve("players.txt"));
        List<int[]> preAssignedTeams = TeamFunctions.importTeams(StatData.COMMUNITY_FOLDER.resolve("preAssignedTeams.txt"));

        // Split the participants in players to optimize and pre-assigned players
        Pool all = determineScores(participants, LocalDate.now());
        Pool optimize = new Pool();
        for (int i = 0; i < all.indices.size(); i++) {
            int index = all.indices.get(i);
            if (preAssignedTeams.stream().noneMatch(team -> contains(team, index))) {
                optimize.add(index, all.names.get(i), all.scores.get(i), 0);
            }
        }
        int teamNumber = optimize.indices.size() / settings.teamSize;

        Pool result = new Pool();
        if (!optimize.indices.isEmpty()) {
            int[] initial = initialTeams(optimize.scoreArray(), teamNumber);
            int[] optimized = optimizeTeams(optimize, initial, teamNumber);

            System.out.println("No constraints:");
            display(optimize, initial);
            System.out.println("Team up constraint:");
            display(optimize, optimized);

            System.out.print("Which team should be picked? (1) no constraints, (2) team up constraint: ");
            Scanner scanner = new Scanner(System.in);
            int[] chosen = scanner.hasNextLine() && scanner.nextLine().trim().equals("1") ? initial : optimized;
            System.out.println();
            for (int i = 0; i < chosen.length; i++) {
                result.add(optimize.indices.get(i), optimize.names.get(i), optimize.scores.get(i), chosen[i]);
            }
        }

        for (int i = 0; i < preAssignedTeams.size(); i++) {
            for (int index : preAssignedTeams.get(i)) {
                int row = all.indices.indexOf(index);
                if (row < 0) throw new IllegalArgumentException("Pre-assigned player " + index + " is not participating");
                result.add(index, all.names.get(row), all.scores.get(row), teamNumber + i + 1);
            }
        }

        // Sort by player index
        Pool sorted = new Pool();
        IntStream.range(0, result.indices.size()).boxed().sorted(Comparator.comparing(result.indices::get))
                .forEach(i -> sorted.add(result.indices.get(i), result.names.get(i), result.scores.get(i), result.teams.get(i)));
        int[] teams = TeamFunctions.eliminateEmptyTeams(sorted.teamArray());

        System.out.println("Final teams:");
        display(sorted, teams);
        StatData.writeOutput("random_teams.mcfunction", joinCommands(teams, sorted.nameArray()), " \n");
        if (PLOT_RESULTS) TeamConnectivityDiagram.show(teams, sorted.nameArray());
    }

    private static boolean contains(int[] team, int index) {
        return Arrays.stream(team).anyMatch(member -> member == index);
    }

    private void display(Pool pool, int[] teams) {
        System.out.println(TeamFunctions.displayResults(teams, pool.indexArray(), pool.nameArray(), pool.scoreArray(), data, settings.teamSize));
    }

    /** Takes the rank of each player and adds noise, which is larger for players with less recent experience. */
    Pool determineScores(List<Participant> participants, LocalDate today) {
        int firstSeason = 0;
        for (int i = data.seasons.size() - 1; i >= 0; i--) {
            if (Period.between(data.seasons.get(i).date(), today).getYears() >= EXPIRATION_YEARS) {
                firstSeason = i + 1;
                break;
            }
        }

        Pool pool = new Pool();
        for (Participant participant : participants) {
            String name = participant.name();
            double rank = participant.rank();
            double experience = 0;
            if (participant.index() <= data.players.size()) {
                StatPlayer player = data.player(participant.index());
                name = player.name;
                if (!Double.isNaN(player.rank)) rank = player.rank;
                for (int i = firstSeason; i < player.participation.length; i++) experience += player.participation[i];
            }
            double noise = settings.noise * Math.exp(-experience) * random.nextGaussian();
            pool.add(participant.index(), name, Math.max(rank + noise, 0), 0);
        }
        return pool;
    }

    /** Combines the best with the worst player, and adds the teammates that bring the score closest to the mean. */
    int[] initialTeams(double[] scores, int teamNumber) {
        int teamSize = settings.teamSize;
        if (teamSize < 2) throw new IllegalArgumentException("Teams need at least 2 players");
        if (teamNumber < 1 || scores.length > teamNumber * (teamSize + 1)) {
            throw new IllegalArgumentException(scores.length + " players can't be divided over teams of " + teamSize + " or " + (teamSize + 1));
        }

        double mean = StatMath.mean(scores);
        List<Integer> available = new ArrayList<>(IntStream.range(0, scores.length).boxed().toList());
        available.sort(Comparator.comparingDouble((Integer player) -> scores[player]).reversed());

        int[] teams = new int[scores.length];
        for (int team = 1; team <= teamNumber; team++) {
            int best = available.remove(0);
            int worst = available.remove(available.size() - 1);
            teams[best] = team;
            teams[worst] = team;
            double total = scores[best] + scores[worst];

            // The last teams get the players that are left over
            int size = teamSize + (teamNumber - team >= scores.length % teamSize ? 0 : 1);
            for (int member = 3; member <= size; member++) {
                int added = available.get(0);
                for (int candidate : available) {
                    if (Math.abs((total + scores[candidate]) / member - mean) < Math.abs((total + scores[added]) / member - mean)) added = candidate;
                }
                available.remove((Integer) added);
                teams[added] = team;
                total += scores[added];
            }
        }
        return teams;
    }

    /** Runs the genetic algorithm until the team scores are within the tolerance, which grows after each failure. */
    int[] optimizeTeams(Pool pool, int[] initial, int teamNumber) {
        double[] scores = pool.scoreArray();
        int[][] adjacency = TeamFunctions.createConnectivityAdjacencyMatrix(data.connections, pool.indexArray());
        // The listeners in TeamPlots can be used instead of null to follow the progress
        GeneticAlgorithm algorithm = new GeneticAlgorithm(
                teams -> TeamFunctions.groupPlayers(teams, scores, teamNumber, settings.teamSize),
                teams -> prioritizeSize(TeamFunctions.constrainTeams(teams, scores, teamNumber, adjacency, settings), teamNumber),
                initial.length, teamNumber, random, null);

        while (true) {
            int[] teams = algorithm.run(initial);
            double[] constraints = TeamFunctions.constrainTeams(teams, scores, teamNumber, adjacency, settings);
            boolean topCorrect = maximum(constraints, 2 * teamNumber, 3 * teamNumber) <= settings.upperTolerance;
            boolean downCorrect = maximum(constraints, 3 * teamNumber, 4 * teamNumber) <= settings.lowerTolerance;
            if (topCorrect && downCorrect) return TeamFunctions.eliminateEmptyTeams(teams);

            if (!topCorrect) {
                if (VERBOSE) System.out.println("Balance is too overpowered, increasing tolerance.");
                if (random.nextBoolean()) settings.upperBound += 1;
                else settings.upperTolerance += 2;
            }
            if (!downCorrect) {
                if (VERBOSE) System.out.println("Balance is too underwhelming, increasing tolerance.");
                if (random.nextBoolean()) settings.lowerBound += 1;
                else settings.lowerTolerance += 2;
            }
        }
    }

    /**
     * Makes a wrong team size worse than any other violation. The initial teams have a correct size, so the result always
     * does as well. Without this, the algorithm can keep returning a wrong size while the tolerances no longer grow.
     */
    private static double[] prioritizeSize(double[] constraints, int teamNumber) {
        for (int i = 0; i < 2 * teamNumber; i++) constraints[i] *= SIZE_PRIORITY;
        return constraints;
    }

    private static double maximum(double[] values, int from, int to) {
        return Arrays.stream(values, from, to).max().orElse(0);
    }

    static List<String> joinCommands(int[] teams, String[] names) {
        List<String> commands = new ArrayList<>();
        for (int team = 1; team <= Arrays.stream(teams).max().orElse(0); team++) {
            for (int i = 0; i < teams.length; i++) {
                if (teams[i] == team) commands.add("team join Team" + (team - 1) + " " + names[i]);
            }
        }
        return commands;
    }
}
