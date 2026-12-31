package uhc.functions.util;

import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.score.OperationType;
import uhc.score.ScoreboardObjectiveId;

import java.util.List;

import static uhc.functions.support.Entities.self;

/**
 * Adds up all types of stone that a player has mined.
 */
public class UpdateMineCountFunction extends GeneratedFunction {

    private static final List<ScoreboardObjectiveId> BLOCKS = List.of(
            ScoreboardObjectiveId.STONE,
            ScoreboardObjectiveId.DEEPSLATE,
            ScoreboardObjectiveId.DIORITE,
            ScoreboardObjectiveId.ANDESITE,
            ScoreboardObjectiveId.GRANITE);

    public UpdateMineCountFunction() {
        super(FunctionPath.UPDATE_MINE_COUNT, "Utility: Update Mine Count");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ScoreboardCommand.setScore(self(), ScoreboardObjectiveId.MINING, 0));
        for (ScoreboardObjectiveId block : BLOCKS) {
            function.addLine(ScoreboardCommand.operation(self(), ScoreboardObjectiveId.MINING, OperationType.ADDITION, self(), block));
        }
    }
}
