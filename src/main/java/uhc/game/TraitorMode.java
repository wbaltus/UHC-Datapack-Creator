package uhc.game;

/**
 * How the traitors are chosen.
 * <p>Every mode starts with two players that have a high rank, are on different teams and have not been a traitor
 * recently.</p>
 */
public enum TraitorMode {

    /** Only the two players with a high rank. */
    TWO_TRAITORS,

    /** Also a third player with any rank, who has not been a traitor recently. */
    THREE_TRAITORS,

    /** Also a random player from each of the first two teams, for a season with two large teams. */
    FIRST_TWO_TEAMS
}
