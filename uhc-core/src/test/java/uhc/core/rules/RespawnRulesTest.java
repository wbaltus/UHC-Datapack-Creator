package uhc.core.rules;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RespawnRulesTest {

    private static final int EARLY = 20 * 60 - 1;
    private static final int LATE = 20 * 60;

    private final GameConfig config = GameConfig.standard();
    private final RespawnRules rules = new RespawnRules();

    @Test
    void earlyKillsDoNotCount() {
        assertTrue(rules.die(config, EARLY, true, false));
        assertTrue(rules.die(config, LATE, false, false));
        assertFalse(rules.isDisabled());
    }

    @Test
    void firstLateKillEndsRespawningForEverybody() {
        assertFalse(rules.die(config, LATE, true, false));
        assertTrue(rules.isDisabled());
        assertFalse(rules.die(config, LATE + 100, false, false));
    }

    @Test
    void traitorsNeverRespawn() {
        assertFalse(rules.die(config, LATE, false, true));
        assertTrue(rules.die(config, LATE, false, false));
    }

    @Test
    void respawningCanStopAtAFixedTime() {
        final GameConfig fixed = new GameConfig(300, 1200, 1200, false, 1200, 1800, 2400, 420, 180, 1, 9,
                config.controlPointRates(), 720, 2400, config.perkScores(), TraitorMode.TWO_TRAITORS);
        assertTrue(rules.die(fixed, EARLY, false, false));
        assertFalse(rules.die(fixed, LATE, false, false));
    }

    @ParameterizedTest
    @CsvSource({"1,1", "2,1", "3,2", "10,5", "19,10", "20,10", "0,1", "26,10"})
    void returnsWithHalfOfTheLowestHealth(int lowest, int expected) {
        assertEquals(expected, RespawnRules.healthAfterRespawn(lowest));
    }
}
