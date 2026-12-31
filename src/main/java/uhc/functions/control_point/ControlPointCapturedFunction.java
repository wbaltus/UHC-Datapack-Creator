package uhc.functions.control_point;

import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.tag.EntityTag;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Messages.announce;
import static uhc.functions.support.Messages.subtitle;
import static uhc.functions.support.Messages.title;

/**
 * Announces that a team has reached the maximum score.
 */
public class ControlPointCapturedFunction extends GeneratedFunction {

    public ControlPointCapturedFunction() {
        super(FunctionPath.CONTROL_POINT_CAPTURED, "Control Point: Captured");
    }

    @Override
    protected void build(Function function) {
        function.addLine(announce("THE CONTROL POINT HAS BEEN CAPTURED!"));
        function.addLine(subtitle("has been captured!"));
        function.addLine(title("The Control Point"));
        function.addLine(call(FunctionPath.TEAMS_HIGHSCORE_ALIVE_CHECK));
        function.addLine(TagCommand.add(admin, EntityTag.CONTROL_POINT_CAPTURED));
    }
}
