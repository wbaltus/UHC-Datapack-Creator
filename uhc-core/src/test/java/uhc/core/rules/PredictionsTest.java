package uhc.core.rules;

import org.junit.jupiter.api.Test;
import uhc.core.rules.Predictions.Participant;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PredictionsTest {

    private static final GameConfig CONFIG = GameConfig.standard();

    private final Predictions predictions = new Predictions();

    private static Participant player(String name, Team team) {
        return new Participant(UUID.nameUUIDFromBytes(name.getBytes()), name, team);
    }

    @Test
    void oneTeamIsLeftWithEveryOrder() {
        final List<Participant> players = List.of(player("a", Team.YELLOW), player("b", Team.YELLOW),
                player("c", Team.BLUE), player("d", Team.BLUE), player("e", Team.RED));
        final Set<Team> winners = EnumSet.noneOf(Team.class);
        for (int seed = 0; seed < 200; seed++) {
            final Random random = new Random(seed);
            predictions.start(players);
            final List<Participant> losers = new ArrayList<>();
            for (int tick = 0; tick < players.size() * CONFIG.predictionInterval() * Match.TICKS_PER_SECOND; tick++) {
                predictions.tick(CONFIG, random).ifPresent(losers::add);
            }
            final Team winner = predictions.winner().orElseThrow();
            assertEquals(losers.size(), losers.stream().distinct().count());
            assertTrue(players.stream().filter(player -> !losers.contains(player)).allMatch(player -> player.team() == winner));
            assertTrue(losers.size() < players.size());
            winners.add(winner);
        }
        assertEquals(EnumSet.of(Team.YELLOW, Team.BLUE, Team.RED), winners);
    }

    @Test
    void eliminatesOnePlayerPerInterval() {
        predictions.start(List.of(player("a", Team.YELLOW), player("b", Team.BLUE), player("c", Team.RED)));
        final int interval = CONFIG.predictionInterval() * Match.TICKS_PER_SECOND;
        for (int tick = 1; tick < interval; tick++) {
            assertEquals(Optional.empty(), predictions.tick(CONFIG, new Random(1)));
        }
        assertTrue(predictions.tick(CONFIG, new Random(1)).isPresent());
        assertFalse(predictions.isDecided());
        assertEquals(Optional.empty(), predictions.winner());
    }

    @Test
    void oneTeamWinsAtOnce() {
        predictions.start(List.of(player("a", Team.YELLOW), player("b", Team.YELLOW)));
        assertEquals(Optional.of(Team.YELLOW), predictions.winner());
    }

    @Test
    void needsPlayersOnATeam() {
        assertThrows(IllegalStateException.class, () -> predictions.start(List.of()));
    }
}
