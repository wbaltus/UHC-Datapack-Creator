package uhc.functions.player_death;

import uhc.command.commands.GameRuleCommand;
import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.gameplay.GameRuleId;
import uhc.resource.tag.EntityTag;

import static uhc.core.Constants.admin;

/**
 * From now on, players that die are out of the game.
 */
public class DisableRespawnFunction extends GeneratedFunction {

    public DisableRespawnFunction() {
        super(FunctionPath.DISABLE_RESPAWN, "Player Death: Disable Respawn");
    }

    @Override
    protected void build(Function function) {
        function.addLine(TagCommand.add(admin, EntityTag.RESPAWN_DISABLED));
        function.addLine(GameRuleCommand.set(GameRuleId.IMMEDIATE_RESPAWN, false));
    }
}
