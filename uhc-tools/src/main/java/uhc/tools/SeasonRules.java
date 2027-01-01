package uhc.tools;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What is different about the results of a season, because the community decided so.
 *
 * @param ranked       whether the season counts for the ranks. If not, nobody wins either
 * @param crowned      whether the first team wins. If not, the positions still count
 * @param disqualified players who get 0 points. They took part, so the season does lower their rank
 */
public record SeasonRules(boolean ranked, boolean crowned, Set<String> disqualified) {

    public static final SeasonRules NONE = new SeasonRules(true, true, Set.of());

    private static final String NO_RANKS = "no_ranks";
    private static final String NO_WINNER = "no_winner";
    private static final String DISQUALIFIED = "disqualified:";

    /** Reads rules such as no_winner and disqualified:Snodog627. */
    public static SeasonRules parse(List<String> rules) {
        boolean ranked = true;
        boolean crowned = true;
        final Set<String> disqualified = new LinkedHashSet<>();
        for (String rule : rules) {
            if (rule.equals(NO_RANKS)) {
                ranked = false;
            } else if (rule.equals(NO_WINNER)) {
                crowned = false;
            } else if (rule.startsWith(DISQUALIFIED) && rule.length() > DISQUALIFIED.length()) {
                disqualified.add(rule.substring(DISQUALIFIED.length()));
            } else {
                throw new IllegalArgumentException("The rule \"" + rule + "\" is not known. Use " + NO_RANKS + ", " + NO_WINNER
                        + " or " + DISQUALIFIED + "<player>.");
            }
        }
        return new SeasonRules(ranked, crowned, disqualified);
    }

    /** @return the rules in the format of {@link #parse}. */
    public List<String> format() {
        final List<String> rules = new ArrayList<>();
        if (!ranked) rules.add(NO_RANKS);
        if (!crowned) rules.add(NO_WINNER);
        disqualified.forEach(player -> rules.add(DISQUALIFIED + player));
        return rules;
    }

    public boolean hasWinner() {
        return ranked && crowned;
    }

    public boolean isDisqualified(String player) {
        return disqualified.contains(player);
    }
}
