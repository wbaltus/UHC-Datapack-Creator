package uhc.functions.startup;

import uhc.arguments.time.VariableGameTime;
import uhc.command.commands.AdvancementCommand;
import uhc.command.commands.ClearCommand;
import uhc.command.commands.EffectCommand;
import uhc.command.commands.ExperienceCommand;
import uhc.command.commands.GameModeCommand;
import uhc.command.commands.GiveCommand;
import uhc.command.commands.KillCommand;
import uhc.command.commands.TimeCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.functions.support.Items;
import uhc.game.GameOptions;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.game.world.WorldData;
import uhc.resource.color.TextColor;
import uhc.resource.effect.EffectId;
import uhc.resource.entity.EntityId;
import uhc.resource.gameplay.GameModeId;

import static uhc.core.Constants.minutesToSeconds;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.team;
import static uhc.functions.support.Messages.longTitles;
import static uhc.functions.support.Messages.normalTitles;
import static uhc.functions.support.Messages.subtitle;
import static uhc.functions.support.Messages.text;
import static uhc.functions.support.Messages.title;

/**
 * Gives all players a fresh start and begins the game.
 */
public class StartGameFunction extends GeneratedFunction {

    /** Minutes in which players take less damage. */
    private static final int RESISTANCE_MINUTES = 20;

    public StartGameFunction() {
        super(FunctionPath.START_GAME, "Startup: Start Game");
    }

    @Override
    protected void build(Function function) {
        function.addLine(TimeCommand.set(VariableGameTime.tick(0)));
        function.addLine(EffectCommand.give(everyone(), EffectId.REGENERATION, 1, 255));
        function.addLine(EffectCommand.give(everyone(), EffectId.SATURATION, 1, 255));
        function.addLine(EffectCommand.give(everyone(), EffectId.RESISTANCE, minutesToSeconds(RESISTANCE_MINUTES), 2, true));
        function.addLine(ClearCommand.create().targets(everyone()));
        function.addLine(GameModeCommand.of(GameModeId.SURVIVAL, everyone()));
        function.addLine(AdvancementCommand.everything(AdvancementCommand.AdvancementAction.REVOKE, everyone()));
        function.addLine(ExperienceCommand.create(ExperienceCommand.ExperienceAction.SET, everyone())
                .amount(0).type(ExperienceCommand.ExperienceType.LEVELS));
        function.addLine(ExperienceCommand.create(ExperienceCommand.ExperienceAction.SET, everyone())
                .amount(0).type(ExperienceCommand.ExperienceType.POINTS));

        if (GameOptions.TEAM_CREATION_IN_GAME) {
            function.addLine(GiveCommand.create(everyone(), Items.teamHorn()));
        } else {
            for (TeamData team : TeamRegistry.ALL) {
                function.addLine(GiveCommand.create(team(team), Items.teamBundle(team)));
            }
        }

        function.addLine(longTitles());
        function.addLine(subtitle(text("World size: ±" + WorldData.getWorldRadius() + " blocks", TextColor.LIGHT_PURPLE)));
        function.addLine(title("Game Starting Now!"));
        function.addLine(normalTitles());
        function.addLine(KillCommand.targets(entities(args().type(EntityId.ITEM))));
        function.addLine(call(FunctionPath.GAME_STARTER));
    }
}
