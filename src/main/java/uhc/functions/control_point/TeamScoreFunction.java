package uhc.functions.control_point;

import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.control_points.ControlPointConfig;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.score.OperationType;
import uhc.score.ScoreboardObjectiveId;

import static uhc.core.Constants.admin;

/**
 * Adds up the scores of a team on all control points, and remembers the highest total.
 */
public class TeamScoreFunction extends GeneratedFunction {

    public TeamScoreFunction() {
        super(FunctionPath.CONTROL_POINT_TEAM_SCORE, "Control Point: Total Score");
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            for (int i = 1; i <= ControlPointConfig.AMOUNT; i++) {
                function.addLine(ScoreboardCommand.operation(
                        team.entity(), ScoreboardObjectiveId.CP_SCORE,
                        i == 1 ? OperationType.ASSIGNMENT : OperationType.ADDITION,
                        team.entity(), ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.CONTROL_POINT, i)));
            }
            function.addLine(ScoreboardCommand.operation(
                    admin, ScoreboardObjectiveId.CP_HIGHSCORE,
                    OperationType.CHOOSING_MAXIMUM,
                    team.entity(), ScoreboardObjectiveId.CP_SCORE));
        }
    }
}
