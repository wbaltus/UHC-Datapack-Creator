package uhc.functions.startup;

import uhc.arguments.entity.Entity;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.color.TextColor;
import uhc.resource.tag.EntityTag;
import uhc.score.ScoreboardObjectiveId;
import uhc.text.TextComponent;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Entities.randomPlayer;
import static uhc.functions.support.Messages.announce;
import static uhc.functions.support.Messages.teamName;
import static uhc.functions.support.Messages.text;

/**
 * Announces the prediction when only one team is left, and otherwise tries again.
 */
public class PredictionsLoopFunction extends GeneratedFunction {

    public PredictionsLoopFunction() {
        super(FunctionPath.PREDICTIONS_LOOP, "Startup: Predictions Result");
    }

    @Override
    protected void build(Function function) {
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            predictPlayer(function);
        } else {
            predictTeam(function);
        }
        function.addLine(ExecuteCommand.create()
                .unlessEntity(entities(args().tag(EntityTag.PREDICTIONS_COMPLETED)))
                .run(callAfterTicks(FunctionPath.PREDICTIONS_LOOP, 1)));
    }

    private void predictTeam(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            final Entity member = player(args().team(team.name()).score(ScoreboardObjectiveId.DEATHS, 0));
            final Entity opponent = player(args().team(team.name(), true).score(ScoreboardObjectiveId.DEATHS, 0));
            function.addLine(ExecuteCommand.create().ifEntity(member).unlessEntity(opponent)
                    .run(TagCommand.add(admin, EntityTag.PREDICTIONS_COMPLETED)));
            function.addLine(ExecuteCommand.create().ifEntity(member).unlessEntity(opponent)
                    .run(announce(teamName(team), text(" WILL WIN THE SEASON!", TextColor.LIGHT_PURPLE))));
        }
    }

    private void predictPlayer(Function function) {
        final Entity candidate = player(args().tag(EntityTag.PREDICTION_CANDIDATE));
        final Entity opponent = player(args().tag(EntityTag.PREDICTION_CANDIDATE, true).score(ScoreboardObjectiveId.DEATHS, 0));
        function.addLine(TagCommand.add(randomPlayer(args().score(ScoreboardObjectiveId.DEATHS, 0)), EntityTag.PREDICTION_CANDIDATE));
        function.addLine(ExecuteCommand.create().unlessEntity(opponent)
                .run(TagCommand.add(admin, EntityTag.PREDICTIONS_COMPLETED)));
        function.addLine(ExecuteCommand.create().unlessEntity(opponent)
                .run(announce(TextComponent.selector(candidate), text(" WILL WIN THE SEASON!", TextColor.LIGHT_PURPLE))));
        function.addLine(TagCommand.remove(candidate, EntityTag.PREDICTION_CANDIDATE));
    }
}
