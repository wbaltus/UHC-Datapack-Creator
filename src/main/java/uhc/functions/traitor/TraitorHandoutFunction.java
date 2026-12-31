package uhc.functions.traitor;

import uhc.arguments.entity.Entity;
import uhc.arguments.entity.SelectorArgumentsBuilder;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.TagCommand;
import uhc.command.commands.TellrawCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.GameSession;
import uhc.game.player.PlayerData;
import uhc.game.player.PlayerRegistry;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.color.TextColor;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.tag.EntityTag;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;
import uhc.text.TextComponent;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Entities.randomPlayer;
import static uhc.functions.support.Entities.self;
import static uhc.functions.support.Entities.team;
import static uhc.functions.support.Messages.join;
import static uhc.functions.support.Messages.subtitle;
import static uhc.functions.support.Messages.text;
import static uhc.functions.support.Messages.title;

/**
 * Chooses the traitors, see {@link TraitorMode}.
 */
public class TraitorHandoutFunction extends GeneratedFunction {

    public TraitorHandoutFunction() {
        super(FunctionPath.TRAITOR_HANDOUT, "Traitor: Choose Traitors");
    }

    @Override
    protected void build(Function function) {
        excludeRecentTraitors(function);

        function.addComment("Two traitors with a high rank, on different teams");
        final Entity experiencedPlayer = randomPlayer(candidate()
                .score(ScoreboardObjectiveId.RANK, Range.min(GameSession.current().getMinTraitorRank())));
        function.addLine(TagCommand.add(experiencedPlayer, EntityTag.TRAITOR));
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ExecuteCommand.create()
                    .ifEntity(player(args().tag(EntityTag.TRAITOR).team(team.name())))
                    .run(TagCommand.add(team(team), EntityTag.DONT_MAKE_TRAITOR)));
        }
        function.addLine(TagCommand.add(everyone(args().tag(EntityTag.TRAITOR).team(true)), EntityTag.DONT_MAKE_TRAITOR));
        function.addLine(TagCommand.add(experiencedPlayer, EntityTag.TRAITOR));

        switch (GameOptions.TRAITOR_MODE) {
            case TWO_TRAITORS -> { }
            case THREE_TRAITORS -> addThirdTraitor(function);
            case FIRST_TWO_TEAMS -> addTraitorsInFirstTeams(function);
        }

        function.addComment("Announce the traitors");
        final Entity traitors = everyone(args().tag(EntityTag.TRAITOR));
        function.addLine(ExecuteCommand.create().as(traitors).run(TellrawCommand.create(self(), join(
                text("You feel like betrayal today. You have become a Traitor. Your faction consists of: ", TextColor.RED).italic(true),
                TextComponent.selector(traitors).italic(true),
                text(".", TextColor.RED).italic(true)))));
        function.addLine(title(text("A Traitor Faction", TextColor.RED).bold(true)));
        function.addLine(subtitle(text("has been founded!", TextColor.DARK_RED).bold(true)));
        function.addLine(call(FunctionPath.TIMER_TRAITOR_5));
        function.addLine(call(FunctionPath.TIMER_TRAITOR_20));
        function.addLine(TagCommand.add(admin, EntityTag.TRAITORS_ASSIGNED));
    }

    /** @return a living player that may become a traitor. */
    private SelectorArgumentsBuilder candidate() {
        return args().limit(1).tag(EntityTag.DONT_MAKE_TRAITOR, true).gamemode(GameModeId.SPECTATOR, true);
    }

    private void excludeRecentTraitors(Function function) {
        final GameSession session = GameSession.current();
        if (session.getTraitorWaitTime() <= 0) {
            return;
        }
        function.addComment("Players that have been a traitor recently have to wait");
        for (PlayerData player : PlayerRegistry.getParticipating()) {
            if (player.getLastTraitor() >= session.getFirstWaitingSeason()) {
                function.addLine(TagCommand.add(Entity.ofName(player.getName()), EntityTag.DONT_MAKE_TRAITOR));
            }
        }
    }

    private void addThirdTraitor(Function function) {
        function.addComment("A third traitor, who can have any rank");
        function.addLine(TagCommand.remove(everyone(), EntityTag.DONT_MAKE_TRAITOR));
        excludeRecentTraitors(function);
        function.addLine(TagCommand.add(everyone(args().tag(EntityTag.TRAITOR)), EntityTag.DONT_MAKE_TRAITOR));
        function.addLine(TagCommand.add(randomPlayer(candidate()), EntityTag.TRAITOR));
    }

    private void addTraitorsInFirstTeams(Function function) {
        function.addComment("One more traitor in each of the first two teams");
        function.addLine(TagCommand.remove(everyone(args().tag(EntityTag.TRAITOR, true)), EntityTag.DONT_MAKE_TRAITOR));
        for (TeamData team : TeamRegistry.ALL.subList(0, 2)) {
            function.addLine(TagCommand.add(randomPlayer(candidate().team(team.name())), EntityTag.TRAITOR));
        }
    }
}
