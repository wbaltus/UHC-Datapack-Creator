package uhc.core.rules;

import org.junit.jupiter.api.Test;
import uhc.core.rules.ControlPoints.Event;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uhc.core.rules.Team.BLUE;
import static uhc.core.rules.Team.RED;
import static uhc.core.rules.Team.YELLOW;

class ControlPointsTest {

    private static final Set<Team> NOBODY = Set.of();
    private static final Set<Team> ALL = Set.of(YELLOW, BLUE, RED);

    private final GameConfig config = GameConfig.standard();
    private final ControlPoints points = new ControlPoints();

    private List<Event> seconds(int seconds, Set<Team> first, Set<Team> second, Set<Team> living) {
        final List<Event> events = new ArrayList<>();
        for (int i = 0; i < seconds; i++) {
            events.addAll(points.tick(config, first, second, living));
        }
        return events;
    }

    @Test
    void oneTeamGetsTwoPointsPerSecond() {
        seconds(10, Set.of(YELLOW), NOBODY, ALL);
        assertEquals(20, points.total(YELLOW));
    }

    @Test
    void nobodyScoresWhenContested() {
        seconds(10, Set.of(YELLOW, BLUE), NOBODY, ALL);
        assertEquals(0, points.total(YELLOW));
        assertEquals(0, points.total(BLUE));
    }

    @Test
    void secondPointOpensAt720AndGivesThreePoints() {
        assertFalse(seconds(359, Set.of(YELLOW), Set.of(BLUE), ALL).contains(new Event.SecondOpened()));
        assertEquals(0, points.total(BLUE));
        assertTrue(seconds(1, Set.of(YELLOW), Set.of(BLUE), ALL).contains(new Event.SecondOpened()));
        assertEquals(720, points.total(YELLOW));

        final List<Event> later = seconds(10, NOBODY, Set.of(BLUE), ALL);
        assertEquals(30, points.total(BLUE));
        assertFalse(later.contains(new Event.SecondOpened()));
    }

    @Test
    void totalAddsBothPoints() {
        seconds(360, Set.of(YELLOW), NOBODY, ALL);
        seconds(10, Set.of(YELLOW), Set.of(YELLOW), ALL);
        assertEquals(720 + 20 + 30, points.total(YELLOW));
    }

    @Test
    void perksComeAtTheirScores() {
        final List<Integer> scores = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            final int before = points.total(YELLOW);
            for (Event event : seconds(1, Set.of(YELLOW), NOBODY, ALL)) {
                if (event instanceof Event.PerkReached perk) {
                    assertEquals(scores.size() + 1, perk.perk());
                    scores.add(before);
                }
            }
        }
        assertEquals(List.of(360, 720, 1440, 1800), scores);
    }

    @Test
    void perksWaitUntilSomebodyIsAlive() {
        seconds(180, Set.of(YELLOW), NOBODY, ALL);
        assertFalse(seconds(5, NOBODY, NOBODY, Set.of(BLUE)).contains(new Event.PerkReached(YELLOW, 1)));
        assertTrue(seconds(1, NOBODY, NOBODY, ALL).contains(new Event.PerkReached(YELLOW, 1)));
    }

    @Test
    void capturedOnceAt2400() {
        assertFalse(seconds(1200, Set.of(RED), NOBODY, ALL).contains(new Event.Captured()));
        assertEquals(List.of(RED), points.winners(config));
        assertTrue(seconds(1, NOBODY, NOBODY, ALL).contains(new Event.Captured()));
        assertFalse(seconds(10, Set.of(RED), NOBODY, ALL).contains(new Event.Captured()));
    }

    @Test
    void announcesArrivalAndDeparture() {
        assertEquals(List.of(new Event.Attacked(1, YELLOW)), seconds(5, Set.of(YELLOW), NOBODY, ALL));
        assertEquals(List.of(new Event.Abandoned(1, YELLOW)), seconds(5, NOBODY, NOBODY, ALL));
    }

    @Test
    void leaderIsTheHighestTeamThatWasOnThePoint() {
        assertNull(points.leader(1));
        seconds(10, Set.of(YELLOW), NOBODY, ALL);
        assertEquals(YELLOW, points.leader(1));
        seconds(9, Set.of(BLUE), NOBODY, ALL);
        assertEquals(YELLOW, points.leader(1));
        seconds(5, Set.of(BLUE), NOBODY, ALL);
        assertEquals(BLUE, points.leader(1));
        assertNull(points.leader(2));
    }
}
