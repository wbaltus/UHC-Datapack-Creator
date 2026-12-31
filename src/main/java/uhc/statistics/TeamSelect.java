package uhc.statistics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Randomly draws teams of 2 or 3 players until their score is close to the mean (TeamSelect.m).
 */
public final class TeamSelect {

    private TeamSelect() {
    }

    /** The rank may be NaN for players without a score. Experience is the number of seasons played. */
    record Candidate(int index, String name, double rank, int experience) {
    }

    record SelectedTeam(List<Candidate> players, double score) {
    }

    /**
     * @param scoreRange   allowed deviation from the mean score
     * @param maxLoops     number of draws after which the allowed deviation is increased
     * @param loopBreak    any team is accepted when the minimum score is at most this value
     * @param teamSize     2 or 3
     * @param totalPairing teams must have played together fewer times than this, for teams of 2 and of 3
     * @param scoreNoise   standard deviation of the noise for new players, reduced with experience
     */
    record Selection(double scoreRange, int maxLoops, double loopBreak, int teamSize, int[] totalPairing, double scoreNoise) {
    }

    static List<SelectedTeam> teamSelect(List<Candidate> players, int[][] timesTogether, Selection selection, Random random) {
        int teamSize = selection.teamSize();
        if (teamSize != 2 && teamSize != 3) throw new IllegalArgumentException("Only teams of 2 or 3 players are supported");

        double meanScore = players.stream().mapToDouble(Candidate::rank).filter(rank -> !Double.isNaN(rank)).sum() / players.size();
        double minimum = meanScore - selection.scoreRange();
        double maximum = meanScore + selection.scoreRange();
        int teamAmount = players.size() / teamSize;
        List<Candidate> remaining = new ArrayList<>(players);
        List<SelectedTeam> teams = new ArrayList<>();

        int loops = 1;
        while (teams.size() < teamAmount) {
            Collections.shuffle(remaining, random);
            List<Candidate> team = new ArrayList<>(remaining.subList(0, teamSize));
            double score = team.stream().mapToDouble(player -> noisyScore(player, selection.scoreNoise(), random)).sum() / teamSize;

            // Players that often played together are only accepted if no other team is found
            boolean balanced = score >= minimum && score <= maximum;
            boolean accepted = balanced && (loops > selection.maxLoops() / 2 || isNewCombination(team, timesTogether, selection));
            if (accepted || minimum <= selection.loopBreak()) {
                teams.add(new SelectedTeam(team, score));
                remaining.removeAll(team);
                loops = 1;
            } else if (++loops >= selection.maxLoops()) {
                minimum -= 5;
                maximum += 5;
                loops = 1;
            }
        }
        return teams;
    }

    private static double noisyScore(Candidate player, double scoreNoise, Random random) {
        if (Double.isNaN(player.rank())) return 0;
        double experience = Math.max(player.experience(), 1);
        return Math.max(player.rank() + scoreNoise / (experience * experience) * random.nextGaussian(), 0);
    }

    private static boolean isNewCombination(List<Candidate> team, int[][] timesTogether, Selection selection) {
        int total = 0;
        int knownPairs = 0;
        for (int i = 0; i < team.size(); i++) {
            for (int j = i + 1; j < team.size(); j++) {
                int times = timesTogether[team.get(i).index()][team.get(j).index()];
                total += times;
                if (times > 0) knownPairs++;
            }
        }
        // In a team of 3, only a single pair may have played together before
        return total < selection.totalPairing()[selection.teamSize() - 2] && (selection.teamSize() == 2 || knownPairs < 2);
    }
}
