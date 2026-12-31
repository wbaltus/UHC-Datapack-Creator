package uhc.functions.startup;

import uhc.command.commands.EffectCommand;
import uhc.command.commands.GameRuleCommand;
import uhc.command.commands.RecipeCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.effect.EffectId;
import uhc.resource.gameplay.GameRuleId;
import uhc.resource.recipe.RecipeId;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.everyone;

/**
 * Sets the rules for the game.
 */
public class SurvivalModeFunction extends GeneratedFunction {

    public SurvivalModeFunction() {
        super(FunctionPath.SURVIVAL_MODE, "Startup: Survival Mode");
    }

    @Override
    protected void build(Function function) {
        function.addLine(GameRuleCommand.set(GameRuleId.COMMAND_BLOCK_OUTPUT, false));
        function.addLine(GameRuleCommand.set(GameRuleId.ADVANCE_TIME, true));
        function.addLine(GameRuleCommand.set(GameRuleId.KEEP_INVENTORY, false));
        function.addLine(GameRuleCommand.set(GameRuleId.SPAWN_MOBS, true));
        function.addLine(GameRuleCommand.set(GameRuleId.BLOCK_DROPS, true));
        function.addLine(GameRuleCommand.set(GameRuleId.DROWNING_DAMAGE, true));
        function.addLine(GameRuleCommand.set(GameRuleId.FALL_DAMAGE, true));
        function.addLine(GameRuleCommand.set(GameRuleId.FIRE_DAMAGE, true));
        function.addLine(GameRuleCommand.set(GameRuleId.IMMEDIATE_RESPAWN, true));
        function.addLine(call(FunctionPath.CLEAR_ENDERCHEST));
        function.addLine(RecipeCommand.create(RecipeCommand.RecipeAction.TAKE, everyone()).recipe(RecipeId.DRAGON_HEAD));
        function.addLine(EffectCommand.clear(everyone(), EffectId.RESISTANCE));
        function.addLine(ScoreboardCommand.setScore(everyone(), ScoreboardObjectiveId.HEARTS, 20));
        function.addLine(ScoreboardCommand.setScore(everyone(), ScoreboardObjectiveId.DAMAGE_TAKEN, 0));
    }
}
