package uhc.functions.traitor;

import uhc.command.commands.ExecuteCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.tag.EntityTag;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;

/**
 * Checks whether only traitors or only other players are left.
 */
public class TraitorCheckFunction extends GeneratedFunction {

    public TraitorCheckFunction() {
        super(FunctionPath.TRAITOR_CHECK, "Traitor: Check Victory");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ExecuteCommand.create()
                .unlessEntity(everyone(args().limit(1).tag(EntityTag.TRAITOR).gamemode(GameModeId.SPECTATOR, true)))
                .run(call(FunctionPath.TEAMS_ALIVE_CHECK)));
        function.addLine(ExecuteCommand.create()
                .unlessEntity(everyone(args().limit(1).tag(EntityTag.TRAITOR, true).gamemode(GameModeId.SPECTATOR, true)))
                .run(call(FunctionPath.VICTORY_MESSAGE_TRAITOR)));
    }
}
