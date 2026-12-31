package uhc.functions.control_point;

import uhc.command.commands.ExecuteCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.control_points.ControlPointConfig;
import uhc.resource.tag.EntityTag;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entity;

/**
 * Updates the control points every second.
 */
public class ControlPointTimerFunction extends GeneratedFunction {

    public ControlPointTimerFunction() {
        super(FunctionPath.TIMER_CONTROL_POINT_20, "Control Point: Timer Every Second");
    }

    @Override
    protected void build(Function function) {
        function.addLine(call(FunctionPath.indexed(FunctionPath.CONTROL_POINT, 1)));
        for (int i = 2; i <= ControlPointConfig.AMOUNT; i++) {
            function.addLine(ExecuteCommand.create()
                    .ifEntity(entity(args().tag(EntityTag.indexed(EntityTag.CONTROL_POINT_ENABLED, i))))
                    .run(call(FunctionPath.indexed(FunctionPath.CONTROL_POINT, i))));
        }
        function.addLine(ExecuteCommand.create()
                .ifEntity(entity(args().score(ScoreboardObjectiveId.CP_HIGHSCORE, Range.min(ControlPointConfig.MAX_SCORE))))
                .unlessEntity(entity(args().tag(EntityTag.CONTROL_POINT_CAPTURED)))
                .run(call(FunctionPath.CONTROL_POINT_CAPTURED)));
        function.addLine(call(FunctionPath.CONTROL_POINT_PERKS_CHECK));
        function.addLine(call(FunctionPath.CONTROL_POINT_TEAM_SCORE));
        function.addLine(ExecuteCommand.create()
                .ifEntity(entity(args().score(ScoreboardObjectiveId.CP_HIGHSCORE, Range.min(ControlPointConfig.SECOND_POINT_SCORE))))
                .unlessEntity(entity(args().tag(EntityTag.indexed(EntityTag.CONTROL_POINT_ENABLED, 2))))
                .run(call(FunctionPath.SECOND_CONTROL_POINT)));
        function.addLine(callAfterTicks(FunctionPath.TIMER_CONTROL_POINT_20, 20));
    }
}
