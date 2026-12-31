package uhc.statistics;

import java.time.LocalDate;

/**
 * @param name       season name, e.g. S62 or S45A
 * @param players    number of participants
 * @param date       date on which the season was played
 * @param teamAmount number of members in the winning team
 */
public record StatSeason(String name, int players, LocalDate date, int teamAmount) {
}
