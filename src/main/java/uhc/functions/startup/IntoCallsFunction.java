package uhc.functions.startup;

import uhc.arguments.coordinate.Vec3;
import uhc.command.commands.EffectCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.command.commands.TeleportCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameSession;
import uhc.resource.effect.EffectId;
import uhc.resource.world.DimensionId;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.everyone;

/**
 * Brings all players to the start position, where they wait until everybody is in the right call.
 */
public class IntoCallsFunction extends GeneratedFunction {

    /** Long enough to last until the game starts. */
    private static final int WAITING_SECONDS = 99999;

    public IntoCallsFunction() {
        super(FunctionPath.INTO_CALLS, "Startup: Into Calls");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ExecuteCommand.create().in(DimensionId.OVERWORLD)
                .run(TeleportCommand.create()
                        .targets(everyone())
                        .location(Vec3.fromBlockPos(GameSession.current().getStartPosition()))));
        function.addLine(ScoreboardCommand.setScore(everyone(), ScoreboardObjectiveId.DEATHS, 0));
        function.addLine(ScoreboardCommand.setScore(everyone(), ScoreboardObjectiveId.KILLS, 0));
        function.addLine(EffectCommand.give(everyone(), EffectId.RESISTANCE, WAITING_SECONDS, 4, true));
    }
}
