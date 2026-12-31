package uhc.functions.control_point;

import uhc.arguments.block.Block;
import uhc.arguments.block.BlockPos;
import uhc.arguments.block.BlockPredicate;
import uhc.arguments.block.ColumnPos;
import uhc.command.MinecraftCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.FillCommand;
import uhc.command.commands.ForceLoadCommand;
import uhc.command.commands.KillCommand;
import uhc.command.commands.SetBlockCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.blockentity.StructureBlockNBT;
import uhc.data.nbt.blockentity.state.ModeState;
import uhc.data.nbt.entity.items.ItemEntityNBT;
import uhc.data.nbt.item.ItemNBT;
import uhc.functions.GeneratedFunction;
import uhc.game.control_points.ControlPointConfig;
import uhc.game.control_points.ControlPointData;
import uhc.game.control_points.ControlPointRegistry;
import uhc.resource.block.BlockId;
import uhc.resource.block.BlockTagId;
import uhc.resource.block.structure_block.StructureBlockMode;
import uhc.resource.block.structure_block.StructureMirror;
import uhc.resource.block.structure_block.StructureRotation;
import uhc.resource.entity.EntityId;
import uhc.resource.item.ItemId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;

/**
 * Builds all possible control points, so that players do not know which ones will be used.
 */
public class SpawnControlPointsFunction extends GeneratedFunction {

    /** The height of the structure block above the control point. */
    private static final int STRUCTURE_HEIGHT = 11;

    public SpawnControlPointsFunction() {
        super(FunctionPath.SPAWN_CONTROL_POINTS, "Control Point: Buildings");
    }

    @Override
    protected void build(Function function) {
        for (ControlPointData controlPoint : ControlPointRegistry.getAll()) {
            function.addComment(controlPoint.toString());
            final BlockPos pos = controlPoint.getPos();
            final ColumnPos column = ColumnPos.fromBlockPos(pos);
            function.addLine(in(controlPoint, ForceLoadCommand.add(column)));
            function.addLine(in(controlPoint, SetBlockCommand.create(pos.getPosRelative(0, STRUCTURE_HEIGHT, 0), createStructureBlock(controlPoint))));
            function.addLine(in(controlPoint, SetBlockCommand.create(pos.getPosRelative(0, STRUCTURE_HEIGHT - 1, 0), Block.create(BlockId.REDSTONE_BLOCK))
                    .mode(SetBlockCommand.SetMode.DESTROY)));
            function.addLine(in(controlPoint, FillCommand.create(
                    pos.getPosRelative(0, STRUCTURE_HEIGHT + 1, 0),
                    pos.atHeight(ControlPointConfig.BEAM_HEIGHT - 1),
                    Block.create(BlockId.GLASS)).filter(BlockPredicate.create(BlockTagId.BLOCK_BEACON_LIGHT))));
            function.addLine(in(controlPoint, ForceLoadCommand.remove(column)));
        }
        function.addComment("The jukebox at spawn drops its record");
        function.addLine(KillCommand.targets(entities(args().type(EntityId.ITEM)
                .nbt(ItemEntityNBT.create().item(ItemNBT.create(ItemId.MUSIC_DISC_STAL).count(1))))));
    }

    private ExecuteCommand in(ControlPointData controlPoint, MinecraftCommand command) {
        return ExecuteCommand.create().in(controlPoint.getDimension()).run(command);
    }

    private Block createStructureBlock(ControlPointData controlPoint) {
        return Block.create(BlockId.STRUCTURE_BLOCK)
                .withState(ModeState.LOAD)
                .withData(StructureBlockNBT.create()
                        .metadata("")
                        .mirror(StructureMirror.NONE)
                        .author("?")
                        .rotation(StructureRotation.NONE)
                        .mode(StructureBlockMode.LOAD)
                        .name(controlPoint.getStructure())
                        .offset(-ControlPointConfig.RADIUS, -13, -ControlPointConfig.RADIUS)
                        .size(13, 14, 13)
                        .ignoreEntities(true)
                        .powered(false)
                        .showBoundingBox(true)
                        .seed(0)
                        .integrity(1));
    }
}
