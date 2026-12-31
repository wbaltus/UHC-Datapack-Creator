package uhc.core.rules;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

/** Chooses the traitors. */
public final class TraitorSelector {

    /**
     * A living player.
     *
     * @param lastTraitor the last season in which the player was a traitor, or 0.
     */
    public record Candidate(String name, Team team, int rank, double lastTraitor) {}

    private final TraitorMode mode;
    private final int minimumRank;
    private final double firstWaitingSeason;
    private final RandomGenerator random;

    /**
     * @param minimumRank        the minimum rank of the first two traitors.
     * @param firstWaitingSeason players that were a traitor in this season or later have to wait.
     */
    public TraitorSelector(TraitorMode mode, int minimumRank, double firstWaitingSeason, RandomGenerator random) {
        this.mode = mode;
        this.minimumRank = minimumRank;
        this.firstWaitingSeason = firstWaitingSeason;
        this.random = random;
    }

    /** @return the first of the last seasons in which a traitor has to wait, given the time that they wait. */
    public static double firstWaitingSeason(List<Double> seasons, int waitTime) {
        if (waitTime <= 0 || seasons.isEmpty()) {
            return Double.POSITIVE_INFINITY;
        }
        return seasons.stream().sorted().toList().get(Math.max(0, seasons.size() - waitTime));
    }

    public Set<Candidate> select(List<Candidate> living) {
        final Set<Candidate> traitors = new LinkedHashSet<>();
        final Predicate<Candidate> experienced = player -> !isWaiting(player) && player.rank() >= minimumRank;

        final Optional<Candidate> first = pick(living, experienced);
        first.ifPresent(traitors::add);
        final Optional<Candidate> second = pick(living, experienced.and(player ->
                !traitors.contains(player) && first.map(Candidate::team).filter(team -> team == player.team()).isEmpty()));
        second.ifPresent(traitors::add);

        switch (mode) {
            case TWO_TRAITORS -> { }
            case THREE_TRAITORS -> pick(living, player -> !isWaiting(player) && !traitors.contains(player)).ifPresent(traitors::add);
            case FIRST_TWO_TEAMS -> {
                // Like in the datapack, this can choose the second traitor again. Then there is one traitor less.
                for (Team team : List.of(Team.YELLOW, Team.BLUE)) {
                    pick(living, player -> player.team() == team && !first.equals(Optional.of(player))).ifPresent(traitors::add);
                }
            }
        }
        return traitors;
    }

    private boolean isWaiting(Candidate player) {
        return player.lastTraitor() >= firstWaitingSeason;
    }

    private Optional<Candidate> pick(List<Candidate> players, Predicate<Candidate> condition) {
        final List<Candidate> possible = new ArrayList<>(players.stream().filter(condition).toList());
        return possible.isEmpty() ? Optional.empty() : Optional.of(possible.get(random.nextInt(possible.size())));
    }
}
