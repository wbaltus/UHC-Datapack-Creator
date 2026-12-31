package uhc.functions.control_point;

import uhc.arguments.entity.SelectorArgumentsBuilder;
import uhc.command.commands.ExecuteCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.control_points.Perk;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.gameplay.GameModeId;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.player;

/**
 * Checks whether a team has enough points for the next perk.
 */
public class PerksCheckFunction extends GeneratedFunction {

    public PerksCheckFunction() {
        super(FunctionPath.CONTROL_POINT_PERKS_CHECK, "Control Point: Check Perks");
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            for (Perk perk : Perk.ALL) {
                function.addLine(ExecuteCommand.create()
                        .ifScore(team.entity(), ScoreboardObjectiveId.CP_SCORE, Range.min(perk.score()))
                        .ifEntity(player(alive(team).score(ScoreboardObjectiveId.RECEIVED_PERK, Range.max(perk.id() - 1))))
                        .as(player(alive(team)))
                        .run(call(FunctionPath.indexed(FunctionPath.PERK, perk.id()))));
            }
        }
    }

    private SelectorArgumentsBuilder alive(TeamData team) {
        return args().gamemode(GameModeId.SPECTATOR, true).team(team.name());
    }
}
