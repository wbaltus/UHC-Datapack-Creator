package uhc.functions.player_death;

import uhc.arguments.coordinate.Vec3;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.SummonCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.entity.items.ItemEntityNBT;
import uhc.data.nbt.item.ItemNBT;
import uhc.data.nbt.item.components.ProfileComponent;
import uhc.functions.GeneratedFunction;
import uhc.game.player.PlayerData;
import uhc.game.player.PlayerRegistry;
import uhc.resource.block.BlockId;
import uhc.resource.entity.EntityId;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.player;

/**
 * Drops the head of the player that died.
 */
public class DropHeadsFunction extends GeneratedFunction {

    public DropHeadsFunction() {
        super(FunctionPath.DROP_PLAYER_HEADS, "Player Death: Drop Heads");
    }

    @Override
    protected void build(Function function) {
        for (PlayerData player : PlayerRegistry.getParticipating()) {
            function.addLine(ExecuteCommand.create()
                    .at(player(args().name(player.getName()).score(ScoreboardObjectiveId.DEATHS, 1)))
                    .run(SummonCommand.entity(EntityId.ITEM, Vec3.relative(0, 0, 0),
                            ItemEntityNBT.create().item(ItemNBT.create(BlockId.PLAYER_HEAD)
                                    .count(1)
                                    .add(ProfileComponent.create(player.getName()))))));
        }
    }
}
