package uhc.functions.display;

import uhc.arguments.entity.Entity;
import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.player.PlayerData;
import uhc.game.player.PlayerRegistry;
import uhc.score.DisplaySlot;
import uhc.score.ScoreboardObjectiveId;

/**
 * Shows the rank of all players in the sidebar.
 */
public class DisplayRankFunction extends GeneratedFunction {

    public DisplayRankFunction() {
        super(FunctionPath.DISPLAY_RANK, "Display: Ranks");
    }

    @Override
    protected void build(Function function) {
        for (PlayerData player : PlayerRegistry.getParticipating()) {
            function.addLine(ScoreboardCommand.setScore(Entity.ofName(player.getName()), ScoreboardObjectiveId.RANK, player.getRank()));
        }
        function.addLine(ScoreboardCommand.setDisplay(DisplaySlot.SIDEBAR, ScoreboardObjectiveId.RANK));
    }
}
