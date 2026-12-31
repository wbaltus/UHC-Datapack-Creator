package uhc.functions.game_end;

import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.color.TextColor;
import uhc.text.TextComponent;

import static uhc.functions.support.Entities.self;
import static uhc.functions.support.Messages.announce;
import static uhc.functions.support.Messages.join;
import static uhc.functions.support.Messages.subtitle;
import static uhc.functions.support.Messages.text;
import static uhc.functions.support.Messages.title;

/**
 * Announces the victory of a player without a team.
 */
public class SoloVictoryMessageFunction extends GeneratedFunction {

    public SoloVictoryMessageFunction() {
        super(FunctionPath.VICTORY_MESSAGE_SOLO, "Game End: Victory of a Player");
    }

    @Override
    protected void build(Function function) {
        function.addLine(announce(
                TextComponent.selector(self()).color(TextColor.WHITE).bold(false).italic(true),
                text(" HAS ACHIEVED VICTORY!", TextColor.LIGHT_PURPLE)));
        function.addLine(subtitle("Absolute chad."));
        function.addLine(title(join(
                TextComponent.selector(self()).color(TextColor.WHITE).italic(true),
                text(" victorious", TextColor.GOLD).bold(true))));
        function.addLine(call(FunctionPath.VICTORY));
    }
}
