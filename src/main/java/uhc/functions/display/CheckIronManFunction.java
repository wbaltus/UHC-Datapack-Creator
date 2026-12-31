package uhc.functions.display;

import uhc.arguments.entity.Entity;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameRules;
import uhc.resource.tag.EntityTag;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Entities.randomPlayer;

/**
 * Checks whether only one player has not taken any damage yet.
 */
public class CheckIronManFunction extends GeneratedFunction {

    public CheckIronManFunction() {
        super(FunctionPath.CHECK_IRON_MAN, "Display: Check Iron Man");
    }

    @Override
    protected void build(Function function) {
        final Range noDamage = Range.max(GameRules.IRON_MAN_MAX_DAMAGE);
        final Entity candidate = player(args().tag(EntityTag.IRON_MAN_CANDIDATE));
        function.addLine(TagCommand.add(randomPlayer(args().score(ScoreboardObjectiveId.DAMAGE_TAKEN, noDamage)), EntityTag.IRON_MAN_CANDIDATE));
        function.addLine(ExecuteCommand.create()
                .unlessEntity(everyone(args().tag(EntityTag.IRON_MAN_CANDIDATE, true).score(ScoreboardObjectiveId.DAMAGE_TAKEN, noDamage)))
                .as(candidate)
                .run(call(FunctionPath.ANNOUNCE_IRON_MAN)));
        function.addLine(TagCommand.remove(candidate, EntityTag.IRON_MAN_CANDIDATE));
    }
}
