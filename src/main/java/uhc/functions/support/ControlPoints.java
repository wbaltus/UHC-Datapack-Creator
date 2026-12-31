package uhc.functions.support;

import uhc.arguments.block.Block;
import uhc.arguments.block.ColumnPos;
import uhc.arguments.entity.Entity;
import uhc.command.MinecraftCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ForceLoadCommand;
import uhc.command.commands.SetBlockCommand;
import uhc.game.control_points.ControlPointData;
import uhc.resource.block.BlockId;

import java.util.List;
import uhc.score.ScoreHolder;

/**
 * Commands that are used in more than one function of the control points.
 */
public final class ControlPoints {

    private ControlPoints() {}

    /** The height of the block that covers the beacon, above the control point. */
    private static final int COVER_HEIGHT = 3;

    /** @return the commands that remove the block that covers the beacon, so that the beam becomes visible. */
    public static List<MinecraftCommand> openBeacon(ControlPointData controlPoint) {
        final ColumnPos column = ColumnPos.fromBlockPos(controlPoint.getPos());
        return List.of(
                ExecuteCommand.create().in(controlPoint.getDimension()).run(ForceLoadCommand.add(column)),
                ExecuteCommand.create().in(controlPoint.getDimension()).run(SetBlockCommand.create(
                        controlPoint.getPos().getPosRelative(0, COVER_HEIGHT, 0), Block.create(BlockId.AIR))),
                ExecuteCommand.create().in(controlPoint.getDimension()).run(ForceLoadCommand.remove(column)));
    }

    /** @return the name that has a score of 1 when more than one team is on the control point. */
    public static Entity contested(ControlPointData controlPoint) {
        return ScoreHolder.contested(controlPoint).entity();
    }
}
