package uhc.functions.control_point;

import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.control_points.ControlPointData;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.score.ComparatorType;
import uhc.score.OperationType;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.core.Constants.admin;

/**
 * Remembers the team with the highest score among the teams that have been on a control point.
 */
public class ControlPointRecordsFunction extends GeneratedFunction {

    private final ControlPointData controlPoint;

    public ControlPointRecordsFunction(ControlPointData controlPoint) {
        super(FunctionPath.indexed(FunctionPath.CONTROL_POINT_UPDATE_RECORDS, controlPoint.getId()), "Control Point: Records of Control Point " + controlPoint.getId());
        this.controlPoint = controlPoint;
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(hasRecord(team).run(ScoreboardCommand.setScore(admin, indexed(ScoreboardObjectiveId.COLOR_CP), team.getId())));
            function.addLine(hasRecord(team).run(ScoreboardCommand.operation(
                    admin, indexed(ScoreboardObjectiveId.DISPLAY_CP),
                    OperationType.ASSIGNMENT,
                    team.entity(), ScoreboardObjectiveId.CP_SCORE)));
        }
    }

    private ExecuteCommand hasRecord(TeamData team) {
        return ExecuteCommand.create()
                .ifScore(team.scoreHolder(), indexed(ScoreboardObjectiveId.ON_CP), Range.min(1))
                .ifScore(team.entity(), ScoreboardObjectiveId.CP_SCORE, ComparatorType.GREATER,
                        admin, indexed(ScoreboardObjectiveId.DISPLAY_CP));
    }

    private ScoreboardObjectiveId indexed(ScoreboardObjectiveId objective) {
        return ScoreboardObjectiveId.indexed(objective, controlPoint.getId());
    }
}
