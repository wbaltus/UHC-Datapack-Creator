package uhc.functions.display;

import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.color.TextColor;

import static uhc.functions.support.Messages.broadcast;
import static uhc.functions.support.Messages.text;

/**
 * Reminds players that PvP is not allowed yet.
 */
public class PvpMessageFunction extends GeneratedFunction {

    public PvpMessageFunction() {
        super(FunctionPath.MESSAGES_PVP, "Display: PvP Message");
    }

    @Override
    protected void build(Function function) {
        function.addLine(broadcast(text("PVP IS NOT ALLOWED UNTIL DAY 2!", TextColor.GRAY)));
    }
}
