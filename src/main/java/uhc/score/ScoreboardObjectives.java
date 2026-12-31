package uhc.score;

import uhc.game.GameOptions;
import uhc.game.control_points.ControlPointConfig;
import uhc.resource.block.BlockId;
import uhc.resource.item.ItemId;
import uhc.text.TextComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * All scoreboard objectives of the datapack.
 * <p>Objectives with {@code displaySidebar} take turns in the sidebar during the game.</p>
 */
public final class ScoreboardObjectives {

    private ScoreboardObjectives() {}

    /** @return the objectives that are needed for the active game options, in the order of the sidebar. */
    public static List<ScoreboardObjective> getActive() {
        final List<ScoreboardObjective> result = new ArrayList<>(List.of(
                dummy(ScoreboardObjectiveId.ELAPSED_TIME).displayName(TextComponent.text("Elapsed Time")),
                dummy(ScoreboardObjectiveId.REAL_TIME).displayName(TextComponent.text("Elapsed Time")).displaySidebar(true),
                dummy(ScoreboardObjectiveId.GAME_TIME).displayName(TextComponent.text("Elapsed Time")),
                dummy(ScoreboardObjectiveId.SIDEBAR_TIME),
                objective(ScoreboardObjectiveId.HEARTS, ScoreboardCriteria.HEALTH),
                objective(ScoreboardObjectiveId.APPLES, ScoreboardCriteria.used(ItemId.GOLDEN_APPLE))
                        .displayName(TextComponent.text("Golden Apple")).displaySidebar(true),
                objective(ScoreboardObjectiveId.STONE, ScoreboardCriteria.mined(BlockId.STONE)),
                objective(ScoreboardObjectiveId.DIORITE, ScoreboardCriteria.mined(BlockId.DIORITE)),
                objective(ScoreboardObjectiveId.ANDESITE, ScoreboardCriteria.mined(BlockId.ANDESITE)),
                objective(ScoreboardObjectiveId.GRANITE, ScoreboardCriteria.mined(BlockId.GRANITE)),
                objective(ScoreboardObjectiveId.DEEPSLATE, ScoreboardCriteria.mined(BlockId.DEEPSLATE)),
                dummy(ScoreboardObjectiveId.MINING)
                        .displayName(TextComponent.text("I like mining-leaderboard")).displaySidebar(true),
                objective(ScoreboardObjectiveId.DEATHS, ScoreboardCriteria.DEATH_COUNT),
                objective(ScoreboardObjectiveId.KILLS, ScoreboardCriteria.PLAYER_KILL_COUNT).displaySidebar(true),
                dummy(ScoreboardObjectiveId.RANK),
                dummy(ScoreboardObjectiveId.MIN_HEALTH),
                dummy(ScoreboardObjectiveId.VICTORY),
                dummy(ScoreboardObjectiveId.WOLF_AGE),
                dummy(ScoreboardObjectiveId.RANDOM_QUOTES),
                objective(ScoreboardObjectiveId.DAMAGE_TAKEN, ScoreboardCriteria.custom(CustomStatistics.DAMAGE_TAKEN))));

        for (int i = 0; i < 4; i++) {
            result.add(dummy(ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.COLLAR_CHECK, i)));
        }
        if (GameOptions.CONTROL_POINTS) {
            result.addAll(controlPoints());
        }
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            result.addAll(teamCreation());
        }
        return List.copyOf(result);
    }

    /** @return the objectives that take turns in the sidebar. */
    public static List<ScoreboardObjective> getSidebar() {
        return getActive().stream().filter(ScoreboardObjective::isDisplaySidebar).toList();
    }

    private static List<ScoreboardObjective> controlPoints() {
        final List<ScoreboardObjective> result = new ArrayList<>(List.of(
                dummy(ScoreboardObjectiveId.CP_SCORE)
                        .displayName(TextComponent.text("Control Point score")).displaySidebar(true),
                dummy(ScoreboardObjectiveId.CP_HIGHSCORE),
                dummy(ScoreboardObjectiveId.RECEIVED_PERK)));
        for (int i = 1; i <= ControlPointConfig.AMOUNT; i++) {
            result.add(dummy(ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.CONTROL_POINT, i)));
            result.add(dummy(ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.ON_CP, i)));
            result.add(dummy(ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.PREV_CP, i)));
            result.add(dummy(ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.DISPLAY_CP, i)));
            result.add(dummy(ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.COLOR_CP, i)));
        }
        return result;
    }

    private static List<ScoreboardObjective> teamCreation() {
        final List<ScoreboardObjective> result = new ArrayList<>(List.of(
                objective(ScoreboardObjectiveId.TEMP_KILLS, ScoreboardCriteria.PLAYER_KILL_COUNT),
                dummy(ScoreboardObjectiveId.IS_KILLER),
                dummy(ScoreboardObjectiveId.FOUND_TEAM),
                dummy(ScoreboardObjectiveId.DISTANCE),
                objective(ScoreboardObjectiveId.TIMES_CALLED, ScoreboardCriteria.used(ItemId.GOAT_HORN))));
        for (Axis axis : Axis.values()) {
            result.add(dummy(axis.getPosition()));
            result.add(dummy(axis.getSquare()));
        }
        return result;
    }

    /** The three directions, used to calculate the distance between players. */
    public enum Axis {
        X, Y, Z;

        public ScoreboardObjectiveId getPosition() {
            return new AxisObjective(ScoreboardObjectiveId.POS, this);
        }

        public ScoreboardObjectiveId getSquare() {
            return new AxisObjective(ScoreboardObjectiveId.SQUARE, this);
        }
    }

    private record AxisObjective(ScoreboardObjectiveId base, Axis axis) implements ScoreboardObjectiveId {
        @Override public String getObjectiveName() { return base.getObjectiveName() + axis; }
        @Override public String toString() { return getObjectiveName(); }
    }

    private static ScoreboardObjective dummy(ScoreboardObjectiveId id) {
        return objective(id, ScoreboardCriteria.DUMMY);
    }

    private static ScoreboardObjective objective(ScoreboardObjectiveId id, ScoreboardCriteria criteria) {
        return new ScoreboardObjective(id, criteria);
    }
}
