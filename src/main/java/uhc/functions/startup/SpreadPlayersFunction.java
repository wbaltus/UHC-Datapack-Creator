package uhc.functions.startup;

import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.SpreadPlayersCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.world.WorldData;
import uhc.resource.world.DimensionId;

import static uhc.functions.support.Entities.everyone;

/**
 * Spreads the teams across the world.
 */
public class SpreadPlayersFunction extends GeneratedFunction {

    public SpreadPlayersFunction() {
        super(FunctionPath.SPREAD_PLAYERS, "Startup: Spread Players");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ExecuteCommand.create().in(DimensionId.OVERWORLD)
                .run(SpreadPlayersCommand.create(WorldData.CENTER, WorldData.getSpreadDistance(), WorldData.getSpreadRange(),
                        !GameOptions.TEAM_CREATION_IN_GAME, everyone())));
    }
}
