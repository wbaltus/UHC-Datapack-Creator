package uhc.functions.startup;

import uhc.command.commands.ScheduleCommand;
import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.GameRules;
import uhc.resource.tag.EntityTag;

import static uhc.core.Constants.admin;
import static uhc.core.Constants.minutesToSeconds;

/**
 * Starts the timers that keep the game running.
 */
public class GameStarterFunction extends GeneratedFunction {

    public GameStarterFunction() {
        super(FunctionPath.GAME_STARTER, "Startup: Start Timers");
    }

    @Override
    protected void build(Function function) {
        function.addLine(call(FunctionPath.TIMER_MAIN_1));
        function.addLine(call(FunctionPath.TIMER_MAIN_5));
        function.addLine(call(FunctionPath.TIMER_MAIN_20));
        function.addLine(callAfterSeconds(FunctionPath.DISPLAY_QUOTES, minutesToSeconds(GameRules.QUOTE_MINUTES)));
        function.addLine(call(FunctionPath.MESSAGES_SCHEDULE_SINGLE));
        function.addLine(ScheduleCommand.clear(FunctionPath.TIMER_DEVELOPER_20));
        if (!GameOptions.RESPAWN_BEFORE_KILLS) {
            function.addLine(callAfterSeconds(FunctionPath.DISABLE_RESPAWN, minutesToSeconds(GameRules.RESPAWN_MINUTES)));
        }
        function.addLine(TagCommand.add(admin, EntityTag.GAME_STARTED));
    }
}
