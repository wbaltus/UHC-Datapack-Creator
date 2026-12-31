package uhc;

import uhc.core.Application;
import uhc.logging.CustomConsoleFormatter;

import java.io.IOException;
import java.util.logging.ConsoleHandler;
import java.util.logging.Handler;
import java.util.logging.Logger;

/**
 * Starts the program. See {@link Application} for the steps.
 */
public final class Main {

    private Main() {}

    public static void main(String[] args) throws IOException {
        setUpLogging();
        new Application().run(args);
    }

    /** Uses the same short format for all messages in the console. */
    private static void setUpLogging() {
        final Logger root = Logger.getLogger("");
        for (Handler handler : root.getHandlers()) {
            root.removeHandler(handler);
        }
        final Handler console = new ConsoleHandler();
        console.setFormatter(new CustomConsoleFormatter());
        root.addHandler(console);
    }
}
