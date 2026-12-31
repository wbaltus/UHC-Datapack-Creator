package uhc.team;

import uhc.data.files.CommunityFiles;
import uhc.data.files.CommunityFiles.ConnectionLine;
import uhc.game.GameSession;
import uhc.game.player.PlayerData;
import uhc.game.player.PlayerRegistry;
import uhc.game.team.TeamRegistry;
import uhc.statistics.StatData;
import uhc.statistics.TeamFunctions.Participant;
import uhc.statistics.TeamFunctions.Settings;
import uhc.statistics.TeamProgress;
import uhc.statistics.TeamSelectorV2;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Scanner;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

/**
 * Divides the participating players into teams with {@link TeamSelectorV2}, and stores who played together.
 */
public final class TeamGenerator {

    private final CommunityFiles files;
    private final StatData statistics;
    private final double season;
    private final List<PlayerData> players;
    private final List<int[]> preAssignedTeams;
    /** The number of players without a pre-assigned team. */
    private final int playersToDivide;

    /** Loads the players, their statistics and the pre-assigned teams. */
    public TeamGenerator(GameSession session) throws IOException {
        this.files = new CommunityFiles(session.getMode());
        this.statistics = StatData.loadLatest(files.getFolder());
        this.season = readSeason(session.getUhcNumber());
        this.players = PlayerRegistry.getParticipating();
        this.preAssignedTeams = readPreAssignedTeams();
        this.playersToDivide = players.size() - preAssignedTeams.stream().mapToInt(team -> team.length).sum();
        if (playersToDivide > 0 && getPossibleTeamSizes().isEmpty()) {
            throw new IOException("Team Error: " + playersToDivide + " player(s) cannot be divided into teams of at least 2 players, with 2 to "
                    + TeamRegistry.ALL.size() + " teams in total.");
        }
        if (preAssignedTeams.size() > TeamRegistry.ALL.size()) {
            throw new IOException("Team Error: There are " + preAssignedTeams.size() + " pre-assigned teams, but only "
                    + TeamRegistry.ALL.size() + " teams are possible.");
        }
    }

    /**
     * Lets the user choose the team size and the composition.
     *
     * @param progress is informed of each better composition.
     */
    public List<List<PlayerData>> runInteractive(Scanner scanner, TeamProgress progress) throws IOException {
        final int teamSize = playersToDivide > 0 ? askTeamSize(scanner) : suggestTeamSize();
        final List<List<PlayerData>> teams = select(teamSize, () -> askComposition(scanner), progress);

        System.out.println("Should playerconnections be updated in official files? (y/n)");
        saveConnections(teams, scanner.nextLine().trim().equals("y"));
        return teams;
    }

    /** Uses the suggested team size and the optimized composition without asking anything. */
    public List<List<PlayerData>> runAutomatic(boolean updateOfficialFiles) throws IOException {
        final List<List<PlayerData>> teams = select(suggestTeamSize(), () -> true, TeamProgress.NONE);
        saveConnections(teams, updateOfficialFiles);
        return teams;
    }

    private List<List<PlayerData>> select(int teamSize, BooleanSupplier useOptimized, TeamProgress progress) {
        final List<Participant> participants = players.stream()
                .map(player -> new Participant(player.getId(), player.getName(), player.getRank()))
                .toList();
        return new TeamSelectorV2(statistics, Settings.forTeamSize(teamSize), new Random())
                .select(participants, preAssignedTeams, useOptimized, progress)
                .getTeams().stream()
                .map(team -> team.stream().map(this::findPlayer).toList())
                .toList();
    }

    // ---- Questions ----

    private int askTeamSize(Scanner scanner) {
        final List<Integer> possible = getPossibleTeamSizes();
        final int suggestion = suggestTeamSize();
        while (true) {
            System.out.println("How many players per team? Possible: " + possible + ". Press Enter for " + suggestion + ".");
            final String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                return suggestion;
            }
            for (int size : possible) {
                if (input.equals(String.valueOf(size))) {
                    return size;
                }
            }
        }
    }

    private boolean askComposition(Scanner scanner) {
        while (true) {
            System.out.println("Which teams should be used? (1) no constraints, (2) team up constraint");
            final String input = scanner.nextLine().trim();
            if (input.equals("1") || input.equals("2")) {
                return input.equals("2");
            }
        }
    }

    // ---- Team size ----

    /** @return the sizes for which every team has that many players, or one more, and there are at least two teams. */
    private List<Integer> getPossibleTeamSizes() {
        return IntStream.rangeClosed(2, playersToDivide).filter(this::isPossible).boxed().toList();
    }

    private boolean isPossible(int teamSize) {
        final int teams = playersToDivide / teamSize;
        final int totalTeams = teams + preAssignedTeams.size();
        return playersToDivide <= teams * (teamSize + 1) && totalTeams >= 2 && totalTeams <= TeamRegistry.ALL.size();
    }

    private int suggestTeamSize() {
        final int suggestion = determineTeamSize();
        final List<Integer> possible = getPossibleTeamSizes();
        return possible.isEmpty() || possible.contains(suggestion) ? suggestion : possible.get(0);
    }

    private int determineTeamSize() {
        if (!preAssignedTeams.isEmpty()) return 2;
        if (playersToDivide % 4 == 0 && playersToDivide >= 16) return 4;
        if (playersToDivide % 3 == 0) return 3;
        if (playersToDivide % 2 == 0) return 2;
        return playersToDivide % 3 == 1 ? 3 : 2;
    }

    // ---- Files ----

    private static double readSeason(String uhcNumber) throws IOException {
        try {
            return Double.parseDouble(uhcNumber);
        } catch (NumberFormatException e) {
            throw new IOException("Team Error: uhcNumber in uhc_data.txt has to be a number to create teams, but it is \"" + uhcNumber + "\".", e);
        }
    }

    private List<int[]> readPreAssignedTeams() throws IOException {
        final List<int[]> result = new ArrayList<>();
        final List<Integer> used = new ArrayList<>();
        for (List<Integer> team : files.readPreAssignedTeams()) {
            for (int id : team) {
                if (players.stream().noneMatch(player -> player.getId() == id)) {
                    throw new IOException("Team Error: Player " + id + " has a pre-assigned team, but does not participate.");
                }
                if (used.contains(id)) {
                    throw new IOException("Team Error: Player " + id + " is in the pre-assigned teams more than once.");
                }
                used.add(id);
            }
            result.add(team.stream().mapToInt(Integer::intValue).toArray());
        }
        return result;
    }

    private PlayerData findPlayer(int id) {
        return players.stream().filter(player -> player.getId() == id).findFirst().orElseThrow();
    }

    /** Adds this season to the connections between all teammates. */
    private void saveConnections(List<List<PlayerData>> teams, boolean official) throws IOException {
        final List<ConnectionLine> existing = files.readPlayerConnections();
        final List<ConnectionLine> updated = new ArrayList<>();
        for (List<PlayerData> team : teams) {
            for (int i = 0; i < team.size(); i++) {
                for (int j = i + 1; j < team.size(); j++) {
                    updated.add(addSeason(existing, team.get(i).getId(), team.get(j).getId()));
                }
            }
        }
        files.updatePlayerConnections(updated, official);
    }

    private ConnectionLine addSeason(List<ConnectionLine> existing, int first, int second) {
        for (ConnectionLine line : existing) {
            if (line.player1() == first && line.player2() == second || line.player1() == second && line.player2() == first) {
                final List<Double> seasons = new ArrayList<>(line.seasons());
                if (!seasons.contains(season)) {
                    seasons.add(season);
                }
                return new ConnectionLine(line.player1(), line.player2(), seasons);
            }
        }
        return new ConnectionLine(Math.min(first, second), Math.max(first, second), List.of(season));
    }
}
