package uhc.functions.display;

import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;

import static uhc.functions.support.Messages.announce;
import static uhc.functions.support.Messages.title;

/**
 * Announces how many minutes are left until the death match.
 */
public class MinutesRemainingFunction extends GeneratedFunction {

    private final int minutes;

    public MinutesRemainingFunction(int minutes) {
        super(FunctionPath.indexed(FunctionPath.TIMER_MINUTE, minutes), "Display: " + minutes + " Minute(s) Remaining");
        this.minutes = minutes;
    }

    @Override
    protected void build(Function function) {
        function.addLine(announce(minutes + " MINUTE(S) REMAINING"));
        function.addLine(title(minutes + " minute(s) remaining"));
    }
}
