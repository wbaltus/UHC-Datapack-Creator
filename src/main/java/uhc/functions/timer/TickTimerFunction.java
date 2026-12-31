package uhc.functions.timer;

import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.GameRules;
import uhc.resource.tag.EntityTag;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.core.Constants.admin;
import static uhc.core.Constants.minutesToTicks;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;

/**
 * Runs 20 times per second and starts the events that happen once in a game.
 */
public class TickTimerFunction extends GeneratedFunction {

    public TickTimerFunction() {
        super(FunctionPath.TIMER_MAIN_1, "Timer: Every Tick");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ScoreboardCommand.addScore(admin, ScoreboardObjectiveId.GAME_TIME, 1));
        if (GameOptions.CARE_PACKAGES) {
            startOnce(function, GameRules.CARE_PACKAGE_MINUTES, EntityTag.CARE_PACKAGES_DROPPED, FunctionPath.DROP_CAREPACKAGES);
        }
        if (GameOptions.CONTROL_POINTS) {
            startOnce(function, GameRules.CONTROL_POINT_MINUTES, EntityTag.indexed(EntityTag.CONTROL_POINT_ENABLED, 1), FunctionPath.INITIALIZE_CONTROL_POINT);
        }
        if (GameOptions.TRAITOR_FACTION) {
            startOnce(function, GameRules.TRAITOR_MINUTES, EntityTag.TRAITORS_ASSIGNED, FunctionPath.TRAITOR_HANDOUT);
        }
        function.addLine(call(FunctionPath.UPDATE_MIN_HEALTH));
        function.addLine(call(FunctionPath.HORSE_FROST_WALKER));
        function.addLine(call(FunctionPath.LOCATE_TEAMMATE));
        function.addLine(callAfterTicks(FunctionPath.TIMER_MAIN_1, 1));
    }

    /** Runs an event after some minutes, unless its tag shows that it already happened. */
    private void startOnce(Function function, int minutes, EntityTag completed, FunctionPath event) {
        function.addLine(ExecuteCommand.create()
                .ifEntity(entities(args().score(ScoreboardObjectiveId.GAME_TIME, Range.min(minutesToTicks(minutes)))))
                .unlessEntity(entities(args().tag(completed)))
                .run(call(event)));
    }
}
