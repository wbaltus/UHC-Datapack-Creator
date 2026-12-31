package uhc.core.rules;

import org.junit.jupiter.api.Test;
import uhc.core.rules.VictoryRules.Living;
import uhc.core.rules.VictoryRules.Winner;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uhc.core.rules.Team.BLUE;
import static uhc.core.rules.Team.RED;
import static uhc.core.rules.Team.YELLOW;

class VictoryRulesTest {

    private static final Optional<Winner> NOBODY = Optional.empty();
    private static final Optional<Winner> TRAITORS = Optional.of(Winner.TRAITORS);

    private static Living loyal(Team team) {
        return new Living(team, false);
    }

    private static Living traitor(Team team) {
        return new Living(team, true);
    }

    private static Optional<Winner> team(Team team) {
        return Optional.of(new Winner(team));
    }

    @Test
    void lastTeamWins() {
        assertEquals(team(BLUE), VictoryRules.lastAlive(List.of(loyal(BLUE), loyal(BLUE))));
        assertEquals(NOBODY, VictoryRules.lastAlive(List.of(loyal(BLUE), loyal(RED))));
        assertEquals(NOBODY, VictoryRules.lastAlive(List.of()));
    }

    @Test
    void lastTeamWinsBeforeTheTraitorsAreChosen() {
        final Match match = new Match();
        match.start();
        final List<Living> living = List.of(loyal(YELLOW), loyal(YELLOW));
        assertEquals(team(YELLOW), VictoryRules.lastAlive(living));
        assertTrue(match.win(GameConfig.standard(), living.size()));
    }

    @Test
    void teamWithATraitorHasNotWonYet() {
        assertEquals(NOBODY, VictoryRules.lastAlive(List.of(loyal(BLUE), traitor(BLUE))));
    }

    @Test
    void traitorsWinTogether() {
        assertEquals(TRAITORS, VictoryRules.lastAlive(List.of(traitor(BLUE), traitor(RED))));
    }

    @Test
    void capturedByATeamWithALoyalPlayer() {
        assertEquals(team(RED), VictoryRules.captured(List.of(RED), List.of(traitor(RED), loyal(RED), loyal(BLUE))));
    }

    @Test
    void capturedByOnlyTraitors() {
        assertEquals(TRAITORS, VictoryRules.captured(List.of(RED), List.of(traitor(RED), loyal(BLUE))));
    }

    @Test
    void deadTeamCannotCapture() {
        assertEquals(NOBODY, VictoryRules.captured(List.of(YELLOW), List.of(loyal(BLUE))));
        assertEquals(team(BLUE), VictoryRules.captured(List.of(YELLOW, BLUE), List.of(loyal(BLUE))));
    }
}
