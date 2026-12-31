package uhc.core.rules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.random.RandomGenerator;

/**
 * Predicts the winner of the season: a random player is eliminated every moment, until one team is left. The players are chosen at the
 * start, so that somebody who loses the connection still has the same chance. It only has simple fields, so that it can be saved.
 */
public final class Predictions {

    public record Participant(UUID id, String name, Team team) {}

    private List<Participant> left = new ArrayList<>();
    private long ticks;

    /** @param players the players on a team. Others cannot win, so they do not take part. */
    public void start(Collection<Participant> players) {
        if (players.isEmpty()) {
            throw new IllegalStateException("Nobody is on a team. Assign the teams before the predictions.");
        }
        left = new ArrayList<>(players);
        ticks = 0;
    }

    /** Moves the clock one tick. @return the player that is eliminated now. */
    public Optional<Participant> tick(GameConfig config, RandomGenerator random) {
        ticks++;
        if (isDecided() || ticks % ((long) config.predictionInterval() * Match.TICKS_PER_SECOND) != 0) {
            return Optional.empty();
        }
        return Optional.of(left.remove(random.nextInt(left.size())));
    }

    public boolean isDecided() {
        return left.stream().map(Participant::team).distinct().count() <= 1;
    }

    /** @return the predicted winner, once one team is left. */
    public Optional<Team> winner() {
        return isDecided() ? left.stream().map(Participant::team).findFirst() : Optional.empty();
    }
}
