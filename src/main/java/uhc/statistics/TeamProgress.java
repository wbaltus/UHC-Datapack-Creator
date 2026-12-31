package uhc.statistics;

/**
 * Follows the team selector while it is searching.
 */
public interface TeamProgress {

    /** Ignores the progress. */
    TeamProgress NONE = new TeamProgress() {
        @Override
        public void start(String[] names, double[] scores, int teamSize) {
        }

        @Override
        public void update(int[] teams) {
        }
    };

    /** Is called once, before the first composition. */
    void start(String[] names, double[] scores, int teamSize);

    /** @param teams the team of each player, from 1. Players without a team have 0. */
    void update(int[] teams);
}
