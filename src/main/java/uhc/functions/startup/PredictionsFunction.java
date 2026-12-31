package uhc.functions.startup;

import uhc.arguments.coordinate.Vec3;
import uhc.arguments.entity.Entity;
import uhc.command.commands.EffectCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.GameModeCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.command.commands.TagCommand;
import uhc.command.commands.TeleportCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.effect.EffectId;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.tag.EntityTag;
import uhc.resource.world.DimensionId;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Messages.announce;

/**
 * Kills all players at once. The team that dies last is the prediction for this season.
 */
public class PredictionsFunction extends GeneratedFunction {

    public PredictionsFunction() {
        super(FunctionPath.PREDICTIONS, "Startup: Predictions");
    }

    @Override
    protected void build(Function function) {
        function.addLine(EffectCommand.clear(everyone()));
        function.addLine(EffectCommand.give(everyone(), EffectId.REGENERATION, 1, 255));

        function.addComment("Changing the gamemode stops players from flying");
        final Entity flyingPlayers = everyone(args().tag(EntityTag.IS_FLYING));
        function.addLine(TagCommand.add(everyone(args().gamemode(GameModeId.ADVENTURE, true)), EntityTag.IS_FLYING));
        function.addLine(GameModeCommand.of(GameModeId.ADVENTURE, flyingPlayers));
        function.addLine(GameModeCommand.of(GameModeId.CREATIVE, flyingPlayers));
        function.addLine(TagCommand.remove(flyingPlayers, EntityTag.IS_FLYING));

        function.addLine(ScoreboardCommand.setScore(everyone(), ScoreboardObjectiveId.DEATHS, 0));
        function.addLine(ExecuteCommand.create().in(DimensionId.OVERWORLD)
                .run(TeleportCommand.create().targets(everyone()).location(Vec3.absolute(0, -100, 0))));
        function.addLine(announce("PREDICTIONS STARTED! GOOD LUCK"));
        function.addLine(call(FunctionPath.PREDICTIONS_LOOP));
    }
}
