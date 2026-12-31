package uhc.functions.control_point;

import uhc.arguments.block.ColumnPos;
import uhc.arguments.entity.Entity;
import uhc.command.commands.AttributeCommand;
import uhc.command.commands.BossbarCommand;
import uhc.command.commands.ForceLoadCommand;
import uhc.command.commands.SummonCommand;
import uhc.command.commands.TagCommand;
import uhc.command.commands.WaypointCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.entity.mobs.ArmorStandNBT;
import uhc.functions.GeneratedFunction;
import uhc.functions.support.ControlPoints;
import uhc.game.control_points.ControlPointData;
import uhc.game.control_points.ControlPointRegistry;
import uhc.game.world.WorldData;
import uhc.resource.attribute.AttributeId;
import uhc.resource.color.TextColor;
import uhc.resource.entity.EntityId;
import uhc.resource.tag.EntityTag;

import java.util.List;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entity;
import static uhc.functions.support.Messages.subtitle;
import static uhc.functions.support.Messages.title;

/**
 * Opens the first control point, and shows all control points on the locator bar.
 */
public class InitializeControlPointFunction extends GeneratedFunction {

    public InitializeControlPointFunction() {
        super(FunctionPath.INITIALIZE_CONTROL_POINT, "Control Point: Start");
    }

    @Override
    protected void build(Function function) {
        function.addLine(subtitle("is now enabled!"));
        function.addLine(title("Control Point 1"));
        final List<ControlPointData> controlPoints = ControlPointRegistry.getActivePoints();
        for (ControlPointData controlPoint : controlPoints) {
            function.addLine(BossbarCommand.set(controlPoint.getBossbar().getId()).visible(true));
        }
        function.addAll(ControlPoints.openBeacon(controlPoints.get(0)));
        for (ControlPointData controlPoint : controlPoints) {
            addWaypoint(function, controlPoint);
        }
        function.addLine(call(FunctionPath.TIMER_CONTROL_POINT_20));
        function.addLine(TagCommand.add(admin, EntityTag.indexed(EntityTag.CONTROL_POINT_ENABLED, 1)));
    }

    /** An invisible armor stand that all players see on their locator bar. */
    private void addWaypoint(Function function, ControlPointData controlPoint) {
        final Entity waypoint = entity(args().tag(controlPoint.name()));
        function.addLine(ForceLoadCommand.add(ColumnPos.fromBlockPos(controlPoint.getPos())));
        function.addLine(SummonCommand.entity(EntityId.ARMOR_STAND, controlPoint.getPos(),
                ArmorStandNBT.create()
                        .invulnerable(true)
                        .marker(true)
                        .invisible(true)
                        .tags(List.of(controlPoint.name().getTagName()))));
        function.addLine(AttributeCommand.setBase(waypoint, AttributeId.WAYPOINT_TRANSMIT_RANGE, WorldData.getWorldDiameter()));
        function.addLine(WaypointCommand.create(waypoint).color(TextColor.WHITE));
    }
}
