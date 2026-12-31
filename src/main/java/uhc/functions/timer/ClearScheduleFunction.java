package uhc.functions.timer;

import uhc.command.commands.ScheduleCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;

import java.util.ArrayList;
import java.util.List;

/**
 * Stops everything that has been scheduled, so that a new game can start.
 */
public class ClearScheduleFunction extends GeneratedFunction {

    public ClearScheduleFunction() {
        super(FunctionPath.CLEAR_SCHEDULE, "Timer: Stop All Timers");
    }

    @Override
    protected void build(Function function) {
        final List<FunctionPath> scheduled = new ArrayList<>(List.of(
                FunctionPath.indexed(FunctionPath.TIMER_MINUTE, 2),
                FunctionPath.indexed(FunctionPath.TIMER_MINUTE, 1),
                FunctionPath.DEATH_MATCH,
                FunctionPath.TIMER_MAIN_1,
                FunctionPath.TIMER_MAIN_5,
                FunctionPath.TIMER_MAIN_20));
        if (GameOptions.CONTROL_POINTS) {
            scheduled.add(FunctionPath.TIMER_CONTROL_POINT_20);
        }
        if (GameOptions.TRAITOR_FACTION) {
            scheduled.add(FunctionPath.TIMER_TRAITOR_5);
            scheduled.add(FunctionPath.TIMER_TRAITOR_20);
        }
        scheduled.add(FunctionPath.DISPLAY_QUOTES);
        if (GameOptions.ETERNAL_DAY) {
            scheduled.add(FunctionPath.MESSAGES_ETERNAL_DAY);
        }
        scheduled.add(FunctionPath.MESSAGES_PVP);
        if (!GameOptions.RESPAWN_BEFORE_KILLS) {
            scheduled.add(FunctionPath.DISABLE_RESPAWN);
        }
        scheduled.forEach(path -> function.addLine(ScheduleCommand.clear(path)));
    }
}
