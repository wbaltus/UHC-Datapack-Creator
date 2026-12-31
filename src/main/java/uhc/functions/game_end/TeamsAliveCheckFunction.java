package uhc.functions.game_end;

import uhc.arguments.entity.Entity;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.tag.EntityTag;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Entities.randomPlayer;

/**
 * Checks whether only one team is left.
 */
public class TeamsAliveCheckFunction extends GeneratedFunction {

    public TeamsAliveCheckFunction() {
        super(FunctionPath.TEAMS_ALIVE_CHECK, "Game End: Last Team Alive");
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ExecuteCommand.create()
                    .unlessEntity(everyone(args().limit(1).team(team.name(), true).gamemode(GameModeId.SPECTATOR, true)))
                    .run(call(FunctionPath.indexed(FunctionPath.VICTORY_MESSAGE, team.getId()))));
        }
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            final Entity candidate = player(args().tag(EntityTag.AM_I_WINNING));
            function.addLine(TagCommand.add(randomPlayer(args().team(false).gamemode(GameModeId.SPECTATOR, true)), EntityTag.AM_I_WINNING));
            function.addLine(ExecuteCommand.create()
                    .unlessEntity(player(args().tag(EntityTag.AM_I_WINNING, true).gamemode(GameModeId.SPECTATOR, true)))
                    .as(candidate)
                    .run(call(FunctionPath.VICTORY_MESSAGE_SOLO)));
            function.addLine(TagCommand.remove(candidate, EntityTag.AM_I_WINNING));
        }
    }
}
