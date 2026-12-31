package uhc.core.rules;

import java.util.List;

/**
 * The times and limits of the game. All times are in seconds.
 *
 * @param pvpMessage          when the message about PvP is shown.
 * @param eternalDay          when it stays day.
 * @param respawnTime         until when everybody respawns.
 * @param respawnBeforeKills  whether players also respawn after that, until the first kill.
 * @param carePackages        when the care packages drop.
 * @param controlPoint        when the first control point opens.
 * @param traitors            when the traitors are chosen.
 * @param quoteInterval       the time between two quotes.
 * @param deathMatchDelay     the time between a victory and the death match.
 * @param predictionInterval  the time between two eliminated players in the predictions.
 * @param ironManDamage       the damage that an iron man may have taken, in tenths of half a heart.
 * @param controlPointRates   the points per second on each control point.
 * @param secondPointScore    the score with which the second control point opens.
 * @param winningScore        the score with which a team captures the control point.
 * @param perkScores          the score for each perk, from low to high.
 * @param traitorMode         how the traitors are chosen.
 */
public record GameConfig(
        int pvpMessage, int eternalDay, int respawnTime, boolean respawnBeforeKills,
        int carePackages, int controlPoint, int traitors, int quoteInterval, int deathMatchDelay,
        int predictionInterval, int ironManDamage, List<Integer> controlPointRates, int secondPointScore, int winningScore,
        List<Integer> perkScores, TraitorMode traitorMode) {

    public GameConfig {
        controlPointRates = List.copyOf(controlPointRates);
        perkScores = List.copyOf(perkScores);
        if (controlPointRates.size() != 2) {
            throw new IllegalArgumentException("The game needs two control points.");
        }
        if (quoteInterval < 1) {
            throw new IllegalArgumentException("The time between quotes has to be at least a second.");
        }
        if (predictionInterval < 1) {
            throw new IllegalArgumentException("The time between two predictions has to be at least a second.");
        }
    }

    /** @return the rules of a normal season. */
    public static GameConfig standard() {
        return new GameConfig(minutes(5), minutes(20), minutes(20), true,
                minutes(20), minutes(30), minutes(40), minutes(7), minutes(3),
                1, 9, List.of(2, 3), 720, 2400,
                List.of(360, 720, 1440, 1800), TraitorMode.FIRST_TWO_TEAMS);
    }

    private static int minutes(int minutes) {
        return minutes * 60;
    }
}
