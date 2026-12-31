package uhc.functions.game_end;

import uhc.arguments.entity.Entity;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameRules;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.tag.EntityTag;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;

/**
 * Starts the death match if more than one player is left, and announces the iron man.
 */
public class VictoryFunction extends GeneratedFunction {

    public VictoryFunction() {
        super(FunctionPath.VICTORY, "Game End: Victory");
    }

    @Override
    protected void build(Function function) {
        final Range noDamage = Range.max(GameRules.IRON_MAN_MAX_DAMAGE);
        final Entity withoutDamage = everyone(args().score(ScoreboardObjectiveId.DAMAGE_TAKEN, noDamage));
        function.addLine(ScoreboardCommand.setScore(admin, ScoreboardObjectiveId.VICTORY, 2));
        function.addLine(ExecuteCommand.create()
                .ifEntity(everyone(args().limit(2).gamemode(GameModeId.SPECTATOR, true)))
                .run(call(FunctionPath.INITIATE_DEATHMATCH)));
        function.addLine(ExecuteCommand.create()
                .unlessEntity(withoutDamage)
                .as(everyone(args().tag(EntityTag.IRON_MAN)))
                .run(call(FunctionPath.ANNOUNCE_IRON_MAN)));
        function.addLine(ExecuteCommand.create().as(withoutDamage).run(call(FunctionPath.ANNOUNCE_IRON_MAN)));
    }
}
