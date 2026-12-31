package uhc.functions.display;

import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.RandomCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameRules;
import uhc.game.GameSession;
import uhc.resource.color.TextColor;
import uhc.score.ScoreboardObjectiveId;

import java.util.List;

import static uhc.core.Constants.admin;
import static uhc.core.Constants.minutesToSeconds;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;
import static uhc.functions.support.Messages.broadcast;
import static uhc.functions.support.Messages.text;

/**
 * Sends a random quote to everybody every few minutes.
 */
public class DisplayQuotesFunction extends GeneratedFunction {

    public DisplayQuotesFunction() {
        super(FunctionPath.DISPLAY_QUOTES, "Display: Quotes");
    }

    @Override
    protected void build(Function function) {
        final List<String> quotes = GameSession.current().getQuotes();
        function.addLine(ExecuteCommand.create()
                .storeResultScore(admin, ScoreboardObjectiveId.RANDOM_QUOTES)
                .run(RandomCommand.create(RandomCommand.RandomAction.VALUE).range(0, quotes.size() - 1)));
        for (int i = 0; i < quotes.size(); i++) {
            function.addLine(ExecuteCommand.create()
                    .ifEntity(entities(args().score(ScoreboardObjectiveId.RANDOM_QUOTES, i)))
                    .run(broadcast(text(quotes.get(i), TextColor.WHITE))));
        }
        function.addLine(callAfterSeconds(FunctionPath.DISPLAY_QUOTES, minutesToSeconds(GameRules.QUOTE_MINUTES)));
    }
}
