package uhc.functions.traitor;

import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.TitleCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.color.TextColor;
import uhc.resource.tag.EntityTag;
import uhc.text.TextComponent;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.self;
import static uhc.functions.support.Messages.join;
import static uhc.functions.support.Messages.text;

/**
 * Shows the traitors who the other traitors are.
 */
public class TraitorActionbarFunction extends GeneratedFunction {

    public TraitorActionbarFunction() {
        super(FunctionPath.TRAITOR_ACTIONBAR, "Traitor: Actionbar");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ExecuteCommand.create()
                .as(everyone(args().tag(EntityTag.TRAITOR)))
                .run(TitleCommand.create(self()).actionbar(join(
                        text(">>> ", TextColor.GOLD),
                        text("Traitor Faction: ", TextColor.LIGHT_PURPLE),
                        TextComponent.selector(everyone(args().tag(EntityTag.TRAITOR))),
                        text(" <<<", TextColor.GOLD)))));
    }
}
