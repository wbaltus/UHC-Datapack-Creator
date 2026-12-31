package uhc.functions.game_end;

import uhc.arguments.coordinate.Vec3;
import uhc.arguments.entity.Entity;
import uhc.arguments.time.VariableGameTime;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.SpreadPlayersCommand;
import uhc.command.commands.TeleportCommand;
import uhc.command.commands.WorldBorderCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.world.WorldData;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.world.DimensionId;

import static uhc.core.Constants.minutesToSeconds;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;

/**
 * Brings the remaining players together in a small world that shrinks in three minutes.
 */
public class DeathMatchFunction extends GeneratedFunction {

    public DeathMatchFunction() {
        super(FunctionPath.DEATH_MATCH, "Game End: Death Match");
    }

    @Override
    protected void build(Function function) {
        function.addLine(WorldBorderCommand.set(400));
        function.addLine(WorldBorderCommand.set(20, VariableGameTime.second(minutesToSeconds(3))));
        function.addLine(ExecuteCommand.create().in(DimensionId.OVERWORLD)
                .run(TeleportCommand.create()
                        .targets(everyone(args().gamemode(GameModeId.SPECTATOR, true)))
                        .location(Vec3.absolute(3, 153, 3))));
        function.addLine(spread(true, everyone(args().gamemode(GameModeId.SPECTATOR, true).withTeam())));
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            function.addLine(spread(false, everyone(args().gamemode(GameModeId.SPECTATOR, true).withoutTeam())));
        }
    }

    private ExecuteCommand spread(boolean keepTeamsTogether, Entity players) {
        return ExecuteCommand.create().in(DimensionId.OVERWORLD)
                .run(SpreadPlayersCommand.create(WorldData.CENTER, 75, 150, keepTeamsTogether, players));
    }
}
