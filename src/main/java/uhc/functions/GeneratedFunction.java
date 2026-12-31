package uhc.functions;

import uhc.arguments.time.VariableGameTime;
import uhc.command.commands.FunctionCommand;
import uhc.command.commands.ScheduleCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.core.Datapack;
import uhc.core.Namespace;

import java.util.Locale;
import java.util.Objects;

/**
 * The base of every Minecraft function.
 * <p>A new function needs a constant in {@link FunctionPath}, a class that extends this class and adds its
 * commands in {@link #build(Function)}, and a line in {@link FunctionModules}.</p>
 */
public abstract class GeneratedFunction implements DatapackFunction {

    private static final String LINE = "================================================";

    private final FunctionPath path;
    private final String title;

    /**
     * @param path  the location of the function in the datapack.
     * @param title a short description that is written at the top of the file.
     */
    protected GeneratedFunction(FunctionPath path, String title) {
        this.path = Objects.requireNonNull(path, "Function Error: FunctionPath cannot be null.");
        this.title = Objects.requireNonNull(title, "Function Error: The title cannot be null.");
    }

    /** Adds the commands to the function. */
    protected abstract void build(Function function);

    @Override
    public final void register(Datapack datapack, Namespace namespace) {
        final Function function = new Function(path);
        function.addComment(LINE);
        function.addComment(title.toUpperCase(Locale.ROOT));
        function.addComment("This file is AUTO-GENERATED. Do not edit.");
        function.addComment("Change it in " + getClass().getName());
        function.addComment(LINE);
        try {
            build(function);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Function Error: Failed to build " + path + ". " + e.getMessage(), e);
        }
        namespace.addComponent(function);
    }

    /** @return a command that runs a function immediately. */
    protected static FunctionCommand call(FunctionPath path) {
        return FunctionCommand.of(path);
    }

    /** @return a command that runs a function after some seconds. */
    protected static ScheduleCommand callAfterSeconds(FunctionPath path, int seconds) {
        return ScheduleCommand.function(path, VariableGameTime.second(seconds));
    }

    /** @return a command that runs a function after some ticks. There are 20 ticks in a second. */
    protected static ScheduleCommand callAfterTicks(FunctionPath path, int ticks) {
        return ScheduleCommand.function(path, VariableGameTime.tick(ticks));
    }
}
