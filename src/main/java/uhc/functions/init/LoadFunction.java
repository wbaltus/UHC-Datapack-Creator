package uhc.functions.init;

import uhc.command.commands.SayCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.core.DatapackConfig;
import uhc.functions.GeneratedFunction;

/**
 * Runs when the server loads the datapack.
 */
public class LoadFunction extends GeneratedFunction {

    public LoadFunction() {
        super(FunctionPath.LOAD, "Initialization: World Load");
    }

    @Override
    protected void build(Function function) {
        function.addLine(SayCommand.create("[UHC] Datapack loaded! Version: " + DatapackConfig.VERSION));
    }
}
