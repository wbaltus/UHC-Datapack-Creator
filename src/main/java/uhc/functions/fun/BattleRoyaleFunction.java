package uhc.functions.fun;

import uhc.arguments.coordinate.Vec3;
import uhc.command.MinecraftCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.GameModeCommand;
import uhc.command.commands.SpreadPlayersCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.world.WorldData;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.world.DimensionId;
import uhc.score.Range;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;

/**
 * Spreads the players on the spawn platform across the world for another round.
 */
public class BattleRoyaleFunction extends GeneratedFunction {

    /** The distance from the platform in which players join. */
    private static final Range PLATFORM = Range.max(20);

    public BattleRoyaleFunction() {
        super(FunctionPath.BATTLE_ROYALE, "Fun: Battle Royale");
    }

    @Override
    protected void build(Function function) {
        function.addLine(atSpawn(GameModeCommand.of(GameModeId.SURVIVAL,
                everyone(args().distance(PLATFORM).gamemode(GameModeId.CREATIVE, true)))));
        function.addLine(atSpawn(SpreadPlayersCommand.create(WorldData.CENTER, WorldData.getSpreadDistance(), WorldData.getSpreadRange(), true,
                everyone(args().distance(PLATFORM).gamemode(GameModeId.SURVIVAL)))));
    }

    private ExecuteCommand atSpawn(MinecraftCommand command) {
        return ExecuteCommand.create()
                .in(DimensionId.OVERWORLD)
                .positioned(Vec3.absolute(0, 151, 0))
                .run(command);
    }
}
