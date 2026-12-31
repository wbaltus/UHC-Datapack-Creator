package uhc.functions.traitor;

import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;

/**
 * Keeps the message for the traitors on the screen.
 */
public class TraitorSecondTimerFunction extends GeneratedFunction {

    public TraitorSecondTimerFunction() {
        super(FunctionPath.TIMER_TRAITOR_20, "Traitor: Timer Every Second");
    }

    @Override
    protected void build(Function function) {
        function.addLine(call(FunctionPath.TRAITOR_ACTIONBAR));
        function.addLine(callAfterTicks(FunctionPath.TIMER_TRAITOR_20, 20));
    }
}
