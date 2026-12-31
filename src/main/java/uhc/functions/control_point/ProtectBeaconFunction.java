package uhc.functions.control_point;

import uhc.arguments.block.Block;
import uhc.arguments.block.BlockPos;
import uhc.arguments.block.BlockPredicate;
import uhc.command.commands.FillCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.control_points.ControlPointConfig;
import uhc.game.control_points.ControlPointData;
import uhc.resource.block.BlockId;
import uhc.resource.block.BlockTagId;

/**
 * Replaces the blocks that would stop the light of the beacon with glass.
 */
public class ProtectBeaconFunction extends GeneratedFunction {

    private final ControlPointData controlPoint;

    public ProtectBeaconFunction(ControlPointData controlPoint) {
        super(FunctionPath.indexed(FunctionPath.PROTECT_BEACON, controlPoint.getId()), "Control Point: Protect Beacon " + controlPoint.getId());
        this.controlPoint = controlPoint;
    }

    @Override
    protected void build(Function function) {
        final BlockPos pos = controlPoint.getPos();
        function.addLine(FillCommand.create(
                        pos.getPosRelative(0, 2, 0),
                        pos.atHeight(ControlPointConfig.BEAM_HEIGHT),
                        Block.create(BlockId.GLASS))
                .filter(BlockPredicate.create(BlockTagId.BLOCK_BEACON_LIGHT)));
    }
}
