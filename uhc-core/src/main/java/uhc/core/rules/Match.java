package uhc.core.rules;

import java.util.ArrayList;
import java.util.List;

/**
 * The phase of the match and the time since the start. It only has simple fields, so that it can be saved.
 */
public final class Match {

    public static final int TICKS_PER_SECOND = 20;

    public enum Phase { LOBBY, PREDICTIONS, READY, RUNNING, VICTORY, DEATH_MATCH }

    private Phase phase = Phase.LOBBY;
    private long ticks;
    /** The tick in which the death match starts, or -1. */
    private long deathMatchAt = -1;

    public Phase phase() {
        return phase;
    }

    public long ticks() {
        return ticks;
    }

    public int seconds() {
        return (int) (ticks / TICKS_PER_SECOND);
    }

    /** @return whether the clock is running. It also runs after a victory. */
    public boolean isStarted() {
        return phase == Phase.RUNNING || phase == Phase.VICTORY || phase == Phase.DEATH_MATCH;
    }

    /** Changes the phase before the start of the match. */
    public void prepare(Phase next) {
        if (isStarted()) {
            throw new IllegalStateException("The match has already started.");
        }
        if (next != Phase.LOBBY && next != Phase.PREDICTIONS && next != Phase.READY) {
            throw new IllegalArgumentException(next + " is not a phase before the match.");
        }
        phase = next;
    }

    public void start() {
        if (isStarted()) {
            throw new IllegalStateException("The match has already started.");
        }
        phase = Phase.RUNNING;
        ticks = 0;
        deathMatchAt = -1;
    }

    /** Moves the clock one tick. @return the events that happen now. */
    public List<MatchEvent> tick(GameConfig config) {
        if (!isStarted()) {
            return List.of();
        }
        ticks++;
        final List<MatchEvent> events = new ArrayList<>();
        addAt(events, config.pvpMessage(), MatchEvent.PVP_MESSAGE);
        addAt(events, config.eternalDay(), MatchEvent.ETERNAL_DAY);
        addAt(events, config.carePackages(), MatchEvent.CARE_PACKAGES);
        addAt(events, config.controlPoint(), MatchEvent.CONTROL_POINT);
        addAt(events, config.traitors(), MatchEvent.TRAITORS);
        if (ticks % ((long) config.quoteInterval() * TICKS_PER_SECOND) == 0) {
            events.add(MatchEvent.QUOTE);
        }
        if (deathMatchAt >= 0) {
            final long left = deathMatchAt - ticks;
            if (left == 120L * TICKS_PER_SECOND) events.add(MatchEvent.TWO_MINUTES_LEFT);
            if (left == 60L * TICKS_PER_SECOND) events.add(MatchEvent.ONE_MINUTE_LEFT);
            if (left == 0) {
                phase = Phase.DEATH_MATCH;
                events.add(MatchEvent.DEATH_MATCH);
            }
        }
        return events;
    }

    /**
     * Registers a victory. There is only one per match.
     *
     * @param living the number of living players. A death match needs at least two.
     * @return whether this is the first victory.
     */
    public boolean win(GameConfig config, int living) {
        if (phase != Phase.RUNNING) {
            return false;
        }
        phase = Phase.VICTORY;
        if (living >= 2) {
            deathMatchAt = ticks + (long) config.deathMatchDelay() * TICKS_PER_SECOND;
        }
        return true;
    }

    private void addAt(List<MatchEvent> events, int seconds, MatchEvent event) {
        if (ticks == (long) seconds * TICKS_PER_SECOND) {
            events.add(event);
        }
    }
}
