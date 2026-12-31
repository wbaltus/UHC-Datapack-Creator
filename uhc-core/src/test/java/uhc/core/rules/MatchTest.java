package uhc.core.rules;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchTest {

    private final GameConfig config = GameConfig.standard();
    private final Match match = new Match();

    /** Runs the clock, and returns the events with the second in which they happened. */
    private Map<Integer, List<MatchEvent>> run(int seconds) {
        final Map<Integer, List<MatchEvent>> result = new TreeMap<>();
        for (int i = 0; i < seconds * Match.TICKS_PER_SECOND; i++) {
            final List<MatchEvent> events = match.tick(config);
            if (!events.isEmpty()) result.put(match.seconds(), events);
        }
        return result;
    }

    @Test
    void eventsHappenOnTime() {
        match.start();
        final Map<Integer, List<MatchEvent>> events = run(41 * 60);
        assertEquals(Map.of(
                5 * 60, List.of(MatchEvent.PVP_MESSAGE),
                7 * 60, List.of(MatchEvent.QUOTE),
                14 * 60, List.of(MatchEvent.QUOTE),
                20 * 60, List.of(MatchEvent.ETERNAL_DAY, MatchEvent.CARE_PACKAGES),
                21 * 60, List.of(MatchEvent.QUOTE),
                28 * 60, List.of(MatchEvent.QUOTE),
                30 * 60, List.of(MatchEvent.CONTROL_POINT),
                35 * 60, List.of(MatchEvent.QUOTE),
                40 * 60, List.of(MatchEvent.TRAITORS)), events);
    }

    @Test
    void clockWaitsForTheStart() {
        assertTrue(run(3000).isEmpty());
        assertEquals(0, match.ticks());
    }

    @Test
    void deathMatchStartsThreeMinutesAfterTheVictory() {
        match.start();
        run(100);
        assertTrue(match.win(config, 2));
        assertEquals(Map.of(
                160, List.of(MatchEvent.TWO_MINUTES_LEFT),
                220, List.of(MatchEvent.ONE_MINUTE_LEFT),
                280, List.of(MatchEvent.DEATH_MATCH)), run(190));
        assertEquals(Match.Phase.DEATH_MATCH, match.phase());
    }

    @Test
    void noDeathMatchWithOnePlayer() {
        match.start();
        assertTrue(match.win(config, 1));
        assertTrue(run(200).isEmpty());
        assertEquals(Match.Phase.VICTORY, match.phase());
    }

    @Test
    void onlyOneVictory() {
        assertFalse(match.win(config, 5));
        match.start();
        assertTrue(match.win(config, 5));
        assertFalse(match.win(config, 5));
    }

    @Test
    void cannotGoBackAfterTheStart() {
        match.prepare(Match.Phase.READY);
        match.start();
        assertThrows(IllegalStateException.class, () -> match.prepare(Match.Phase.LOBBY));
        assertThrows(IllegalStateException.class, match::start);
    }
}
