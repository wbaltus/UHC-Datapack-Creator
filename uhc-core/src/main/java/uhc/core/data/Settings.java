package uhc.core.data;

/**
 * The settings of a season, from {@code uhc_data.txt}.
 *
 * @param season          the number of the season, for example "62".
 * @param communityName   the name in chat messages.
 * @param start           where players gather before the game.
 * @param minTraitorRank  the minimum rank of the first two traitors.
 * @param traitorWaitTime the number of seasons before somebody can be a traitor again, or 0.
 */
public record Settings(String season, String communityName, Location start, int minTraitorRank, int traitorWaitTime) {}
