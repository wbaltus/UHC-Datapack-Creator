package uhc.functions.control_point;

import uhc.command.commands.BossbarCommand;
import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.functions.support.ControlPoints;
import uhc.game.control_points.ControlPointData;
import uhc.game.control_points.ControlPointRegistry;
import uhc.resource.tag.EntityTag;
import uhc.text.TextComponent;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Messages.announce;

/**
 * Opens the second control point, on which teams score faster.
 */
public class SecondControlPointFunction extends GeneratedFunction {

    public SecondControlPointFunction() {
        super(FunctionPath.SECOND_CONTROL_POINT, "Control Point: Second Control Point");
    }

    @Override
    protected void build(Function function) {
        final ControlPointData controlPoint = ControlPointRegistry.getActivePoints().get(1);
        function.addLine(announce("CONTROL POINT 2 IS NOW AVAILABLE!"));
        function.addAll(ControlPoints.openBeacon(controlPoint));
        function.addLine(BossbarCommand.set(controlPoint.getBossbar().getId())
                .name(TextComponent.text("CP2: " + controlPoint.location() + " - FASTER!!")));
        function.addLine(TagCommand.add(admin, EntityTag.indexed(EntityTag.CONTROL_POINT_ENABLED, 2)));
    }
}
