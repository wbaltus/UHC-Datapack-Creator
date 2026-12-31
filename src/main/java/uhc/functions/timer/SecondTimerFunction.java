package uhc.functions.timer;

import uhc.arguments.entity.Entity;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.resource.tag.EntityTag;
import uhc.score.ScoreboardObjectiveId;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.player;

/**
 * Runs every second.
 */
public class SecondTimerFunction extends GeneratedFunction {

    public SecondTimerFunction() {
        super(FunctionPath.TIMER_MAIN_20, "Timer: Every Second");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ExecuteCommand.create()
                .ifEntity(player(args().score(ScoreboardObjectiveId.DEATHS, 1)))
                .run(call(FunctionPath.HANDLE_PLAYER_DEATH)));
        function.addLine(ExecuteCommand.create()
                .unlessEntity(player(args().tag(EntityTag.IRON_MAN)))
                .run(call(FunctionPath.CHECK_IRON_MAN)));
        function.addLine(ExecuteCommand.create().as(everyone()).run(call(FunctionPath.UPDATE_MINE_COUNT)));
        function.addLine(call(FunctionPath.UPDATE_SIDEBAR));
        function.addLine(call(FunctionPath.WOLF_UPDATES));
        if (!GameOptions.TRAITOR_FACTION) {
            function.addLine(ExecuteCommand.create()
                    .ifEntity(entities(args().score(ScoreboardObjectiveId.VICTORY, 1)))
                    .run(call(FunctionPath.TEAMS_ALIVE_CHECK)));
        }

        function.addComment("Show the time in the sidebar");
        function.addLine(ScoreboardCommand.addScore(admin, ScoreboardObjectiveId.ELAPSED_TIME, 1));
        function.addLine(ExecuteCommand.create()
                .storeResultScore(Entity.ofName("CurrentTime"), ScoreboardObjectiveId.REAL_TIME)
                .run(ScoreboardCommand.getScore(admin, ScoreboardObjectiveId.ELAPSED_TIME)));
        function.addLine(callAfterTicks(FunctionPath.TIMER_MAIN_20, 20));
    }
}
