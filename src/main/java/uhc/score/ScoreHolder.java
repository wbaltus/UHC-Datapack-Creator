package uhc.score;

import uhc.arguments.entity.Entity;
import uhc.game.control_points.ControlPointData;
import uhc.game.control_points.Perk;

import java.util.Objects;

/**
 * Names on the scoreboard that are not players. Teams have their own, see {@code TeamData}.
 */
public final class ScoreHolder {

    // Times in the sidebar
    public static final ScoreHolder CURRENT_TIME = new ScoreHolder("CurrentTime");
    public static final ScoreHolder NIGHT_TIME = new ScoreHolder("NightTime");
    public static final ScoreHolder CONTROL_POINTS = new ScoreHolder("ControlPoints");
    public static final ScoreHolder CARE_PACKAGES = new ScoreHolder("CarePackages");
    public static final ScoreHolder TRAITOR_FACTION = new ScoreHolder("TraitorFaction");

    // Control point scores in the sidebar
    public static final ScoreHolder SOLO = new ScoreHolder("Solo");
    public static final ScoreHolder TIME_VICTORY = new ScoreHolder("TimeVictory");

    private final String name;

    private ScoreHolder(String name) {
        this.name = Objects.requireNonNull(name, "Score Holder Error: The name cannot be null.");
    }

    /** @return the name that shows the score that is needed for a perk. */
    public static ScoreHolder of(Perk perk) {
        return new ScoreHolder("Perk" + perk.id());
    }

    /** @return the name that counts the teams on a control point. */
    public static ScoreHolder totalTeamsOn(ControlPointData controlPoint) {
        return new ScoreHolder("TotalTeamsOnCP" + controlPoint.getId());
    }

    /** @return the name that has a score of 1 when more than one team is on the control point. */
    public static ScoreHolder contested(ControlPointData controlPoint) {
        return new ScoreHolder("ContestedCP" + controlPoint.getId());
    }

    /** @return the name as the target of a command. */
    public Entity entity() {
        return Entity.ofName(name);
    }

    @Override
    public String toString() {
        return name;
    }
}
