package uhc.core.rules;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Decides who has won. */
public final class VictoryRules {

    private VictoryRules() {}

    /** A living player. The team is {@code null} if the player has none. */
    public record Living(Team team, boolean traitor) {}

    /** The winner: a team, or the traitors if the team is {@code null}. */
    public record Winner(Team team) {
        public static final Winner TRAITORS = new Winner(null);

        public boolean isTraitors() {
            return team == null;
        }
    }

    /**
     * Checks who is left. This counts during the whole match, so a team can also win before the traitors are chosen.
     *
     * @param living all living players, including those that died but are about to respawn.
     */
    public static Optional<Winner> lastAlive(Collection<Living> living) {
        if (living.isEmpty()) return Optional.empty();
        if (living.stream().allMatch(Living::traitor)) return Optional.of(Winner.TRAITORS);
        if (living.stream().anyMatch(Living::traitor)) return Optional.empty();
        final Team team = living.iterator().next().team();
        return team != null && living.stream().allMatch(player -> player.team() == team)
                ? Optional.of(new Winner(team))
                : Optional.empty();
    }

    /** Checks who has won after the control point was captured. Traitors only win if no loyal teammate is alive. */
    public static Optional<Winner> captured(List<Team> teams, Collection<Living> living) {
        for (Team team : teams) {
            final List<Living> members = living.stream().filter(player -> player.team() == team).toList();
            if (members.stream().anyMatch(player -> !player.traitor())) return Optional.of(new Winner(team));
            if (!members.isEmpty()) return Optional.of(Winner.TRAITORS);
        }
        return Optional.empty();
    }
}
