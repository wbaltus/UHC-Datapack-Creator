package uhc.functions.timer;

import uhc.command.commands.ExecuteCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.player;

/**
 * Runs four times per second.
 */
public class FiveTickTimerFunction extends GeneratedFunction {

    public FiveTickTimerFunction() {
        super(FunctionPath.TIMER_MAIN_5, "Timer: Every 5 Ticks");
    }

    @Override
    protected void build(Function function) {
        function.addLine(call(FunctionPath.REMOVE_BANNED_ITEMS));
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            function.addLine(ExecuteCommand.create()
                    .ifEntity(player(args().score(ScoreboardObjectiveId.TIMES_CALLED, Range.min(1))))
                    .run(call(FunctionPath.UPDATE_PLAYER_DISTANCE)));
        }
        function.addLine(callAfterTicks(FunctionPath.TIMER_MAIN_5, 5));
    }
}
