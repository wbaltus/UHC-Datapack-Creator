package uhc.functions.game_end;

import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;

import static uhc.core.Constants.minutesToSeconds;

/**
 * Counts down three minutes until the death match.
 */
public class InitiateDeathMatchFunction extends GeneratedFunction {

    public InitiateDeathMatchFunction() {
        super(FunctionPath.INITIATE_DEATHMATCH, "Game End: Countdown to the Death Match");
    }

    @Override
    protected void build(Function function) {
        function.addLine(callAfterSeconds(FunctionPath.indexed(FunctionPath.TIMER_MINUTE, 2), minutesToSeconds(1)));
        function.addLine(callAfterSeconds(FunctionPath.indexed(FunctionPath.TIMER_MINUTE, 1), minutesToSeconds(2)));
        function.addLine(callAfterSeconds(FunctionPath.DEATH_MATCH, minutesToSeconds(3)));
    }
}
