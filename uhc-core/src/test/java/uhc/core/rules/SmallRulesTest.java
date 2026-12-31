package uhc.core.rules;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SmallRulesTest {

    @Test
    void ironManIsTheLastWithoutDamage() {
        assertEquals(Optional.empty(), IronManRules.duringMatch(List.of("a", "b")));
        assertEquals(Optional.of("a"), IronManRules.duringMatch(List.of("a")));
        assertEquals(Optional.empty(), IronManRules.duringMatch(List.of()));
    }

    @Test
    void ironManAfterAVictory() {
        assertEquals(List.of("a", "b"), IronManRules.afterVictory(List.of("a", "b"), Optional.empty()));
        assertEquals(List.of("c"), IronManRules.afterVictory(List.of(), Optional.of("c")));
    }

    @Test
    void worldGrowsWithThePlayers() {
        assertEquals(new WorldSize(500, 200, 450), WorldSize.forPlayers(6));
        assertEquals(new WorldSize(750, 200, 500), WorldSize.forPlayers(7));
        assertEquals(new WorldSize(750, 200, 500), WorldSize.forPlayers(20));
        assertEquals(new WorldSize(1000, 450, 750), WorldSize.forPlayers(21));
        assertEquals(225, WorldSize.forPlayers(14).spreadDistance());
        assertEquals(675, WorldSize.forPlayers(14).startRange());
        assertEquals(525, WorldSize.forPlayers(14).respawnRange());
    }
}
