package uhc.game.season;

import java.time.LocalDate;

/**
 * A season that has been played.
 *
 * @param id              the season number, half numbers are used for special editions.
 * @param numberOfPlayers the amount of players that participated.
 * @param date            the day it was played.
 */
public record Season(double id, int numberOfPlayers, LocalDate date) {}
