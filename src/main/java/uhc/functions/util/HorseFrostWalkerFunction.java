package uhc.functions.util;

import uhc.arguments.block.Block;
import uhc.arguments.block.BlockPos;
import uhc.arguments.block.BlockPredicate;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.FillCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.entity.mobs.PlayerNBT;
import uhc.data.nbt.tags.CompoundTag;
import uhc.data.nbt.tags.StringTag;
import uhc.functions.GeneratedFunction;
import uhc.resource.block.BlockId;
import uhc.resource.entity.EntityId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;

/**
 * Turns water below a player on a horse into ice.
 */
public class HorseFrostWalkerFunction extends GeneratedFunction {

    public HorseFrostWalkerFunction() {
        super(FunctionPath.HORSE_FROST_WALKER, "Utility: Horse Frost Walker");
    }

    @Override
    protected void build(Function function) {
        final CompoundTag vehicle = CompoundTag.create("RootVehicle")
                .put(CompoundTag.create("Entity").put(new StringTag("id", EntityId.HORSE.getResourceLocation())));
        function.addLine(ExecuteCommand.create()
                .at(everyone(args().nbt(PlayerNBT.create().rootVehicle(vehicle))))
                .run(FillCommand.create(BlockPos.relative(-2, -2, -2), BlockPos.relative(2, 0, 2), Block.create(BlockId.ICE))
                        .filter(BlockPredicate.create(BlockId.WATER))));
    }
}
