package uhc.statistics;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

/**
 * Adds the results of a season to the statistics and calculates the new ranks (AddRank.m).
 * Update the values in main after each season.
 */
public class AddRank {

    public static void main(String[] args) throws IOException {
        // Data of the previous season
        StatData data = StatData.load("DataS61");

        // Season data
        StatSeason season = new StatSeason(
                "S62",                      // Season name
                14,                         // Total number of players
                LocalDate.of(2026, 2, 28),  // Date of the season
                5);                         // Amount of members in the winning team

        // Usernames of new players. They get the first free indices, in this order
        List<String> newPlayers = List.of("AmericanHawk23");

        // Player data, one entry per participant
        int[] participants = {1, 2, 17, 18, 25, 31, 48, 54, 79, 80, 85, 88, 95, 98};
        int[] kills = {0, 2, 0, 0, 1, 0, 2, 3, 0, 0, 1, 3, 0, 0};
        int[] position = {3, 7, 13, 9, 5, 8, 4, 1, 10, 14, 6, 2, 12, 11};
        int[] winner = {0, 1, 1, 0, 0, 0, 1, 1, 0, 0, 0, 0, 1, 0};

        // Players that were in a team together
        int[][] connections = {
                {1, 2}, {1, 17}, {1, 48}, {1, 54}, {1, 95}, {1, 98},
                {2, 17}, {2, 48}, {2, 54}, {2, 95}, {2, 98},
                {17, 48}, {17, 54}, {17, 95}, {17, 98},
                {18, 25}, {18, 31}, {18, 79}, {18, 80}, {18, 85}, {18, 88},
                {25, 31}, {25, 79}, {25, 80}, {25, 85}, {25, 88},
                {31, 79}, {31, 80}, {31, 85}, {31, 88},
                {48, 54}, {48, 95}, {48, 98},
                {54, 95}, {54, 98},
                {79, 80}, {79, 85}, {79, 88},
                {80, 85}, {80, 88},
                {85, 88},
                {95, 98},
        };

        addRank(data, season, newPlayers, participants, kills, position, winner, connections);

        System.out.println("Would you like to save the data?");
        System.out.println("1\tYES");
        System.out.println("2\tYES (dummy save)");
        System.out.println("3\tNO");
        System.out.print("Make your choice: ");
        switch (new Scanner(System.in).nextLine().trim()) {
            case "1" -> data.save("Data");
            case "2" -> data.save("Data" + season.name());
            default -> System.out.println("Data is not saved.");
        }
    }

    public static void addRank(StatData data, StatSeason season, List<String> newPlayers, int[] participants,
                               int[] kills, int[] position, int[] winner, int[][] connections) {
        int playerAmount = data.players.size() + newPlayers.size();
        if (kills.length != participants.length || position.length != participants.length || winner.length != participants.length) {
            throw new IllegalArgumentException("Kills, position and winner need one entry per participant (" + participants.length + ")");
        }
        if (Arrays.stream(participants).anyMatch(index -> index < 1 || index > playerAmount)) {
            throw new IllegalArgumentException("Participants need an index between 1 and " + playerAmount);
        }

        data.seasons.add(season);
        data.players.forEach(StatPlayer::addSeason);
        for (String name : newPlayers) data.players.add(new StatPlayer(name, data.seasons.size()));

        int last = data.seasons.size() - 1;
        for (int i = 0; i < participants.length; i++) {
            StatPlayer player = data.player(participants[i]);
            player.kills[last] = kills[i];
            player.position[last] = position[i];
            player.winner[last] = winner[i];
            player.participation[last] = 1;
            player.active = true;
        }

        // A pair counts once per season, even if it is listed twice
        Set<List<Integer>> added = new HashSet<>();
        for (int[] pair : connections) {
            if (added.add(List.of(Math.min(pair[0], pair[1]), Math.max(pair[0], pair[1])))) data.addConnection(pair[0], pair[1]);
        }

        RankDetermine.rankDetermine(data);
    }
}
