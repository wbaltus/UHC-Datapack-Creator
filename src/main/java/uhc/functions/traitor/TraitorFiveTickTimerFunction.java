package uhc.functions.traitor;

import uhc.command.commands.ExecuteCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;

/**
 * Checks four times per second whether somebody has won, until there is a victory.
 */
public class TraitorFiveTickTimerFunction extends GeneratedFunction {

    public TraitorFiveTickTimerFunction() {
        super(FunctionPath.TIMER_TRAITOR_5, "Traitor: Timer Every 5 Ticks");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ExecuteCommand.create()
                .ifEntity(entities(args().score(ScoreboardObjectiveId.VICTORY, 1)))
                .run(call(FunctionPath.TRAITOR_CHECK)));
        function.addLine(callAfterTicks(FunctionPath.TIMER_TRAITOR_5, 5));
    }
}
