package uhc.functions.display;

import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameSession;
import uhc.resource.color.TextColor;
import uhc.resource.tag.EntityTag;
import uhc.text.TextComponent;

import static uhc.functions.support.Entities.self;
import static uhc.functions.support.Messages.broadcast;
import static uhc.functions.support.Messages.text;

/**
 * Announces that the player that runs it is the iron man of the season.
 */
public class AnnounceIronManFunction extends GeneratedFunction {

    public AnnounceIronManFunction() {
        super(FunctionPath.ANNOUNCE_IRON_MAN, "Display: Announce Iron Man");
    }

    @Override
    protected void build(Function function) {
        function.addLine(broadcast(
                TextComponent.selector(self()),
                text(" is S" + GameSession.current().getUhcNumber() + " iron man!", TextColor.WHITE)));
        function.addLine(TagCommand.add(self(), EntityTag.IRON_MAN));
    }
}
