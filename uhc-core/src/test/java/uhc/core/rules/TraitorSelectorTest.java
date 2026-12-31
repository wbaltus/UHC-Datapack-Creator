package uhc.core.rules;

import org.junit.jupiter.api.Test;
import uhc.core.rules.TraitorSelector.Candidate;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uhc.core.rules.Team.BLUE;
import static uhc.core.rules.Team.RED;
import static uhc.core.rules.Team.YELLOW;

class TraitorSelectorTest {

    private static final List<Candidate> PLAYERS = List.of(
            new Candidate("yellow1", YELLOW, 80, 0), new Candidate("yellow2", YELLOW, 20, 0),
            new Candidate("yellow3", YELLOW, 70, 62), new Candidate("blue1", BLUE, 60, 0),
            new Candidate("blue2", BLUE, 40, 58), new Candidate("blue3", BLUE, 39, 0),
            new Candidate("red1", RED, 90, 61), new Candidate("red2", RED, 50, 0));

    private static Set<Candidate> select(TraitorMode mode, int seed) {
        return new TraitorSelector(mode, 40, 61, new Random(seed)).select(PLAYERS);
    }

    @Test
    void firstTwoAreExperiencedAndOnDifferentTeams() {
        final Set<String> chosen = new HashSet<>();
        for (int seed = 0; seed < 500; seed++) {
            final List<Candidate> traitors = List.copyOf(select(TraitorMode.TWO_TRAITORS, seed));
            assertEquals(2, traitors.size());
            assertNotEquals(traitors.get(0).team(), traitors.get(1).team());
            traitors.forEach(traitor -> chosen.add(traitor.name()));
        }
        assertEquals(Set.of("yellow1", "blue1", "blue2", "red2"), chosen);
    }

    @Test
    void thirdTraitorCanHaveAnyRankButHasToWait() {
        final Set<String> chosen = new HashSet<>();
        for (int seed = 0; seed < 500; seed++) {
            final Set<Candidate> traitors = select(TraitorMode.THREE_TRAITORS, seed);
            assertEquals(3, traitors.size());
            traitors.forEach(traitor -> chosen.add(traitor.name()));
        }
        assertTrue(chosen.containsAll(Set.of("yellow2", "blue3")));
        assertFalse(chosen.contains("yellow3") || chosen.contains("red1"));
    }

    @Test
    void firstTwoTeamsGetExtraTraitorsWithoutWaiting() {
        final Set<String> chosen = new HashSet<>();
        final Set<Integer> sizes = new HashSet<>();
        for (int seed = 0; seed < 500; seed++) {
            final Set<Candidate> traitors = select(TraitorMode.FIRST_TWO_TEAMS, seed);
            assertTrue(traitors.stream().anyMatch(traitor -> traitor.team() == YELLOW));
            assertTrue(traitors.stream().anyMatch(traitor -> traitor.team() == BLUE));
            sizes.add(traitors.size());
            traitors.forEach(traitor -> chosen.add(traitor.name()));
        }
        assertTrue(chosen.contains("yellow3"));
        assertEquals(Set.of(3, 4), sizes);
    }

    @Test
    void worksWithoutEnoughPlayers() {
        final TraitorSelector selector = new TraitorSelector(TraitorMode.FIRST_TWO_TEAMS, 40, 61, new Random(1));
        assertTrue(selector.select(List.of()).isEmpty());
        assertEquals(1, selector.select(PLAYERS.subList(0, 1)).size());
    }

    @Test
    void waitingSeasons() {
        final List<Double> seasons = List.of(60.0, 62.0, 61.0, 45.1);
        assertEquals(61.0, TraitorSelector.firstWaitingSeason(seasons, 2));
        assertEquals(Double.POSITIVE_INFINITY, TraitorSelector.firstWaitingSeason(seasons, 0));
        assertEquals(45.1, TraitorSelector.firstWaitingSeason(seasons, 10));
    }
}
