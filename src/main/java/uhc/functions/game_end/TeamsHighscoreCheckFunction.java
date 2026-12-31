package uhc.functions.game_end;

import uhc.arguments.entity.Entity;
import uhc.arguments.entity.SelectorArgumentsBuilder;
import uhc.command.commands.ExecuteCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.control_points.ControlPointConfig;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.tag.EntityTag;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;
import static uhc.functions.support.Entities.player;

/**
 * Finds the team that has captured the control point, and checks who of them are still alive.
 */
public class TeamsHighscoreCheckFunction extends GeneratedFunction {

    public TeamsHighscoreCheckFunction() {
        super(FunctionPath.TEAMS_HIGHSCORE_ALIVE_CHECK, "Game End: Control Point Victory");
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            final FunctionPath teamVictory = FunctionPath.indexed(FunctionPath.VICTORY_MESSAGE, team.getId());
            if (GameOptions.TRAITOR_FACTION) {
                final Entity traitor = player(alive(team).tag(EntityTag.TRAITOR));
                final Entity loyalPlayer = player(alive(team).tag(EntityTag.TRAITOR, true));
                function.addLine(captured(team).ifEntity(traitor).unlessEntity(loyalPlayer).run(call(FunctionPath.VICTORY_MESSAGE_TRAITOR)));
                function.addLine(captured(team).ifEntity(loyalPlayer).run(call(teamVictory)));
            } else {
                function.addLine(captured(team).run(call(teamVictory)));
            }
        }
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            checkPlayersWithoutTeam(function);
        }
    }

    private SelectorArgumentsBuilder alive(TeamData team) {
        return args().team(team.name()).gamemode(GameModeId.SPECTATOR, true);
    }

    private ExecuteCommand captured(TeamData team) {
        return ExecuteCommand.create()
                .ifScore(admin, ScoreboardObjectiveId.VICTORY, Range.exact(1))
                .ifScore(team.entity(), ScoreboardObjectiveId.CP_SCORE, Range.min(ControlPointConfig.MAX_SCORE));
    }

    private void checkPlayersWithoutTeam(Function function) {
        final Entity noVictoryYet = entities(args().score(ScoreboardObjectiveId.VICTORY, 1));
        for (int i = 1; i <= ControlPointConfig.AMOUNT; i++) {
            if (GameOptions.TRAITOR_FACTION) {
                final Entity loyalPlayer = player(capturedAlone(i).tag(EntityTag.TRAITOR, true));
                function.addLine(ExecuteCommand.create().ifEntity(noVictoryYet).as(loyalPlayer)
                        .run(call(FunctionPath.VICTORY_MESSAGE_SOLO)));
                function.addLine(ExecuteCommand.create().ifEntity(noVictoryYet).ifEntity(player(capturedAlone(i).tag(EntityTag.TRAITOR)))
                        .run(call(FunctionPath.VICTORY_MESSAGE_TRAITOR)));
            } else {
                function.addLine(ExecuteCommand.create().ifEntity(noVictoryYet).as(player(capturedAlone(i)))
                        .run(call(FunctionPath.VICTORY_MESSAGE_SOLO)));
            }
        }
    }

    private SelectorArgumentsBuilder capturedAlone(int controlPoint) {
        return args().team(false).gamemode(GameModeId.SPECTATOR, true)
                .score(ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.CONTROL_POINT, controlPoint), Range.min(ControlPointConfig.MAX_SCORE));
    }
}
