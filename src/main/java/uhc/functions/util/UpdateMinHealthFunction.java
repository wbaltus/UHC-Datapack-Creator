package uhc.functions.util;

import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.gameplay.GameModeId;
import uhc.score.OperationType;
import uhc.score.ScoreboardObjectiveId;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;

/**
 * Remembers the lowest health of all players, which is used when somebody respawns.
 */
public class UpdateMinHealthFunction extends GeneratedFunction {

    public UpdateMinHealthFunction() {
        super(FunctionPath.UPDATE_MIN_HEALTH, "Utility: Update Lowest Health");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ScoreboardCommand.operation(admin, ScoreboardObjectiveId.MIN_HEALTH, OperationType.CHOOSING_MINIMUM,
                everyone(args().gamemode(GameModeId.SPECTATOR, true)), ScoreboardObjectiveId.HEARTS));
    }
}
