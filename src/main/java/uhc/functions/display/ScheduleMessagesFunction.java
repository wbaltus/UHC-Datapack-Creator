package uhc.functions.display;

import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.GameRules;

import static uhc.core.Constants.minutesToSeconds;

/**
 * Schedules the messages that are sent once in a game.
 */
public class ScheduleMessagesFunction extends GeneratedFunction {

    public ScheduleMessagesFunction() {
        super(FunctionPath.MESSAGES_SCHEDULE_SINGLE, "Display: Schedule Messages");
    }

    @Override
    protected void build(Function function) {
        function.addLine(callAfterSeconds(FunctionPath.MESSAGES_PVP, minutesToSeconds(GameRules.PVP_MESSAGE_MINUTES)));
        if (GameOptions.ETERNAL_DAY) {
            function.addLine(callAfterSeconds(FunctionPath.MESSAGES_ETERNAL_DAY, minutesToSeconds(GameRules.ETERNAL_DAY_MINUTES)));
        }
    }
}
