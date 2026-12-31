package uhc.functions.control_point;

import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.functions.support.ControlPoints;
import uhc.game.control_points.ControlPointData;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

/**
 * Gives points to the team on a control point, if it is the only one there.
 */
public class ControlPointScoreFunction extends GeneratedFunction {

    private final ControlPointData controlPoint;

    public ControlPointScoreFunction(ControlPointData controlPoint) {
        super(FunctionPath.indexed(FunctionPath.CONTROL_POINT_SCORE, controlPoint.getId()), "Control Point: Score of Control Point " + controlPoint.getId());
        this.controlPoint = controlPoint;
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ExecuteCommand.create()
                    .ifScore(team.scoreHolder(), indexed(ScoreboardObjectiveId.ON_CP), Range.min(1))
                    .ifScore(ControlPoints.contested(controlPoint), indexed(ScoreboardObjectiveId.ON_CP), Range.exact(0))
                    .run(ScoreboardCommand.addScore(team.entity(), indexed(ScoreboardObjectiveId.CONTROL_POINT), controlPoint.getRate())));
        }
    }

    private ScoreboardObjectiveId indexed(ScoreboardObjectiveId objective) {
        return ScoreboardObjectiveId.indexed(objective, controlPoint.getId());
    }
}
