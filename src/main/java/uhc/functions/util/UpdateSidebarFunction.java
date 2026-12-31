package uhc.functions.util;

import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.score.DisplaySlot;
import uhc.score.ScoreboardObjective;
import uhc.score.ScoreboardObjectiveId;
import uhc.score.ScoreboardObjectives;

import java.util.List;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;

/**
 * Shows another objective in the sidebar every ten seconds.
 */
public class UpdateSidebarFunction extends GeneratedFunction {

    private static final int SECONDS_PER_OBJECTIVE = 10;

    public UpdateSidebarFunction() {
        super(FunctionPath.UPDATE_SIDEBAR, "Utility: Update Sidebar");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ScoreboardCommand.addScore(admin, ScoreboardObjectiveId.SIDEBAR_TIME, 1));
        final List<ScoreboardObjective> objectives = ScoreboardObjectives.getSidebar();
        for (int i = 0; i < objectives.size(); i++) {
            function.addLine(atTime((i + 1) * SECONDS_PER_OBJECTIVE)
                    .run(ScoreboardCommand.setDisplay(DisplaySlot.SIDEBAR, objectives.get(i).getId())));
        }
        function.addLine(atTime(objectives.size() * SECONDS_PER_OBJECTIVE + 1)
                .run(ScoreboardCommand.reset(admin, ScoreboardObjectiveId.SIDEBAR_TIME)));
    }

    private ExecuteCommand atTime(int seconds) {
        return ExecuteCommand.create().ifEntity(entities(args().score(ScoreboardObjectiveId.SIDEBAR_TIME, seconds)));
    }
}
