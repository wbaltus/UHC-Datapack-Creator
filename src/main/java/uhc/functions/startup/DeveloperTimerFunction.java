package uhc.functions.startup;

import uhc.command.commands.ExecuteCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.tag.EntityTag;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;

/**
 * Checks every second whether a control potion has been thrown, until the game starts.
 */
public class DeveloperTimerFunction extends GeneratedFunction {

    public DeveloperTimerFunction() {
        super(FunctionPath.TIMER_DEVELOPER_20, "Startup: Timer Every Second");
    }

    @Override
    protected void build(Function function) {
        function.addLine(call(FunctionPath.DEVELOPER_POTION_CONTROL));
        function.addLine(ExecuteCommand.create()
                .unlessEntity(entities(args().tag(EntityTag.GAME_STARTED)))
                .run(callAfterTicks(FunctionPath.TIMER_DEVELOPER_20, 20)));
    }
}
