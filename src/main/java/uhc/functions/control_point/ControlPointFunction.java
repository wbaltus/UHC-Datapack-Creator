package uhc.functions.control_point;

import uhc.arguments.block.BlockPos;
import uhc.arguments.entity.Entity;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.functions.support.ControlPoints;
import uhc.game.control_points.ControlPointConfig;
import uhc.game.control_points.ControlPointData;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.gameplay.GameModeId;
import uhc.score.OperationType;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import java.util.List;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;

/**
 * Counts the players of every team near a control point, and updates its score.
 */
public class ControlPointFunction extends GeneratedFunction {

    private static final List<FunctionPath> UPDATES = List.of(
            FunctionPath.CONTROL_POINT_SCORE,
            FunctionPath.CONTROL_POINT_MESSAGES,
            FunctionPath.CONTROL_POINT_UPDATE_RECORDS,
            FunctionPath.CONTROL_POINT_VISUALS);

    private final ScoreboardObjectiveId onControlPoint;
    private final ControlPointData controlPoint;

    public ControlPointFunction(ControlPointData controlPoint) {
        super(FunctionPath.indexed(FunctionPath.CONTROL_POINT, controlPoint.getId()), "Control Point: Update Control Point " + controlPoint.getId());
        this.controlPoint = controlPoint;
        this.onControlPoint = ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.ON_CP, controlPoint.getId());
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ScoreboardCommand.setScore(team.scoreHolder(), onControlPoint, 0));
            function.addLine(ExecuteCommand.create().in(controlPoint.getDimension()).as(playersInside(team))
                    .run(ScoreboardCommand.addScore(team.scoreHolder(), onControlPoint, 1)));
        }

        function.addComment("Nobody scores when there is more than one team");
        final Entity totalTeams = Entity.ofName("TotalTeamsOnCP" + controlPoint.getId());
        final Entity contested = ControlPoints.contested(controlPoint);
        function.addLine(ScoreboardCommand.setScore(totalTeams, onControlPoint, 0));
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ExecuteCommand.create().ifScore(team.scoreHolder(), onControlPoint, Range.min(1))
                    .run(ScoreboardCommand.addScore(totalTeams, onControlPoint, 1)));
        }
        function.addLine(ScoreboardCommand.setScore(contested, onControlPoint, 0));
        function.addLine(ExecuteCommand.create().ifScore(totalTeams, onControlPoint, Range.min(2))
                .run(ScoreboardCommand.setScore(contested, onControlPoint, 1)));

        for (FunctionPath path : UPDATES) {
            function.addLine(call(FunctionPath.indexed(path, controlPoint.getId())));
        }

        function.addComment("Remember who was here, to see changes in the next second");
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ScoreboardCommand.operation(
                    team.scoreHolder(), ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.PREV_CP, controlPoint.getId()),
                    OperationType.ASSIGNMENT,
                    team.scoreHolder(), onControlPoint));
        }
    }

    private Entity playersInside(TeamData team) {
        final BlockPos corner = controlPoint.getPos().getPosRelative(-ControlPointConfig.RADIUS, -1, -ControlPointConfig.RADIUS);
        final int size = 2 * ControlPointConfig.RADIUS;
        return everyone(args()
                .x(corner.getX().format()).y(corner.getY().format()).z(corner.getZ().format())
                .dx(size).dy(size).dz(size)
                .gamemode(GameModeId.SPECTATOR, true)
                .team(team.name()));
    }
}
