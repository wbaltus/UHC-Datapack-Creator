package uhc.functions.display;

import uhc.command.commands.GameRuleCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.gameplay.GameRuleId;

import static uhc.functions.support.Messages.announce;

/**
 * Stops the time after the first night.
 */
public class EternalDayFunction extends GeneratedFunction {

    public EternalDayFunction() {
        super(FunctionPath.MESSAGES_ETERNAL_DAY, "Display: Eternal Day");
    }

    @Override
    protected void build(Function function) {
        function.addLine(announce("DAY TIME HAS ARRIVED & ETERNAL DAY ENABLED!"));
        function.addLine(GameRuleCommand.set(GameRuleId.ADVANCE_TIME, false));
    }
}
