package uhc.functions.control_point;

import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.TellrawCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.control_points.ControlPointData;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.color.TextColor;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Messages.broadcast;
import static uhc.functions.support.Messages.teamName;
import static uhc.functions.support.Messages.text;

/**
 * Announces that a team arrives at a control point or leaves it.
 */
public class ControlPointMessagesFunction extends GeneratedFunction {

    private final ControlPointData controlPoint;

    public ControlPointMessagesFunction(ControlPointData controlPoint) {
        super(FunctionPath.indexed(FunctionPath.CONTROL_POINT_MESSAGES, controlPoint.getId()), "Control Point: Messages of Control Point " + controlPoint.getId());
        this.controlPoint = controlPoint;
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ExecuteCommand.create()
                    .ifScore(team.scoreHolder(), indexed(ScoreboardObjectiveId.ON_CP), Range.min(1))
                    .ifScore(team.scoreHolder(), indexed(ScoreboardObjectiveId.PREV_CP), Range.exact(0))
                    .run(message(team, " IS ATTACKING CONTROL POINT ")));
            function.addLine(ExecuteCommand.create()
                    .ifScore(team.scoreHolder(), indexed(ScoreboardObjectiveId.ON_CP), Range.exact(0))
                    .ifScore(team.scoreHolder(), indexed(ScoreboardObjectiveId.PREV_CP), Range.min(1))
                    .run(message(team, " HAS ABANDONED CONTROL POINT ")));
        }
    }

    private TellrawCommand message(TeamData team, String action) {
        return broadcast(
                text("TEAM ", TextColor.LIGHT_PURPLE),
                teamName(team),
                text(action + controlPoint.getId() + "!", TextColor.LIGHT_PURPLE));
    }

    private ScoreboardObjectiveId indexed(ScoreboardObjectiveId objective) {
        return ScoreboardObjectiveId.indexed(objective, controlPoint.getId());
    }
}
