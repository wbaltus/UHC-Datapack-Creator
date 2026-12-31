package uhc.functions.team_creation;

import uhc.arguments.entity.Entity;
import uhc.arguments.item.ItemPredicate;
import uhc.command.commands.ClearCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.GiveCommand;
import uhc.command.commands.TeamCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.functions.support.Items;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.color.TextColor;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.item.ItemId;
import uhc.resource.tag.EntityTag;
import uhc.text.TextComponent;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Messages.broadcast;
import static uhc.functions.support.Messages.teamName;
import static uhc.functions.support.Messages.text;

/**
 * Puts two players that are close to each other on the first empty team.
 * <p>Only used with {@link GameOptions#TEAM_CREATION_IN_GAME}.</p>
 */
public class JoinTeamFunction extends GeneratedFunction {

    public JoinTeamFunction() {
        super(FunctionPath.JOIN_TEAM, "Team Creation: Join Team");
    }

    @Override
    protected void build(Function function) {
        final Entity searchingPlayer = player(args().tag(EntityTag.LOOKING_FOR_TEAM_MATE));
        final Entity newTeammates = player(args().limit(2).team(false).gamemode(GameModeId.SPECTATOR, true));
        final Entity bothPlayers = player(args().limit(2).gamemode(GameModeId.SPECTATOR, true));

        for (TeamData team : TeamRegistry.ALL.subList(0, TeamRegistry.ALL.size() - 1)) {
            function.addLine(ifTeamIsEmpty(team).at(searchingPlayer).run(broadcast(
                    TextComponent.selector(newTeammates),
                    text(" have decided to join forces as team ", TextColor.WHITE),
                    teamName(team),
                    text("!", TextColor.WHITE))));
            function.addLine(ifTeamIsEmpty(team).at(searchingPlayer).run(TeamCommand.join(team).members(newTeammates)));
        }

        function.addComment("Replace the horns with the bundle of the team");
        function.addLine(ExecuteCommand.create().at(searchingPlayer)
                .run(ClearCommand.create().targets(bothPlayers).item(ItemPredicate.create(ItemId.GOAT_HORN))));
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ExecuteCommand.create()
                    .at(searchingPlayer)
                    .ifEntity(player(args().tag(EntityTag.LOOKING_FOR_TEAM_MATE).team(team.name())))
                    .run(GiveCommand.create(bothPlayers, Items.teamBundle(team))));
        }
    }

    /** The last condition makes sure that players do not join more than one team. */
    private ExecuteCommand ifTeamIsEmpty(TeamData team) {
        return ExecuteCommand.create()
                .unlessEntity(player(args().team(team.name())))
                .ifEntity(player(args().tag(EntityTag.LOOKING_FOR_TEAM_MATE).team(false)));
    }
}
