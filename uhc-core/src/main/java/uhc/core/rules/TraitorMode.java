package uhc.core.rules;

/** How the traitors are chosen. Every mode starts with two high ranked players on different teams. */
public enum TraitorMode {
    /** Only those two players. */
    TWO_TRAITORS,
    /** Also a third player with any rank, who has not been a traitor recently. */
    THREE_TRAITORS,
    /** Also a random player from each of the first two teams, for a season with two large teams. */
    FIRST_TWO_TEAMS
}
