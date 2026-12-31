package uhc.functions.game_end;

import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;

import static uhc.functions.support.Messages.announce;
import static uhc.functions.support.Messages.subtitle;
import static uhc.functions.support.Messages.title;

/**
 * Announces the victory of the traitors.
 */
public class TraitorVictoryMessageFunction extends GeneratedFunction {

    public TraitorVictoryMessageFunction() {
        super(FunctionPath.VICTORY_MESSAGE_TRAITOR, "Game End: Victory of the Traitors");
    }

    @Override
    protected void build(Function function) {
        function.addLine(announce(" TRAITOR VICTORY HAS BEEN ACHIEVED! 3 MINUTES UNTIL THE FINAL DEATHMATCH"));
        function.addLine(subtitle("ggez"));
        function.addLine(title("Traitors Win"));
        function.addLine(call(FunctionPath.VICTORY));
    }
}
