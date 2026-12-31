package uhc.functions.util;

import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.tag.EntityTag;

import static uhc.functions.support.Entities.self;

/**
 * Gives or removes the debug tag of the player that runs it.
 */
public class DebugFunction extends GeneratedFunction {

    private final boolean give;

    public DebugFunction(boolean give) {
        super(give ? FunctionPath.DEBUG_GIVE : FunctionPath.DEBUG_REMOVE, "Utility: " + (give ? "Give" : "Remove") + " Debug Tag");
        this.give = give;
    }

    @Override
    protected void build(Function function) {
        function.addLine(give ? TagCommand.add(self(), EntityTag.DEBUG) : TagCommand.remove(self(), EntityTag.DEBUG));
    }
}
