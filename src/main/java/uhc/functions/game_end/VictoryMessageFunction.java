package uhc.functions.game_end;

import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.team.TeamData;
import uhc.resource.color.TextColor;

import static uhc.functions.support.Messages.announce;
import static uhc.functions.support.Messages.subtitle;
import static uhc.functions.support.Messages.teamName;
import static uhc.functions.support.Messages.text;
import static uhc.functions.support.Messages.title;

/**
 * Announces the victory of a team.
 */
public class VictoryMessageFunction extends GeneratedFunction {

    private final TeamData team;

    public VictoryMessageFunction(TeamData team) {
        super(FunctionPath.indexed(FunctionPath.VICTORY_MESSAGE, team.getId()), "Game End: Victory of " + team.title());
        this.team = team;
    }

    @Override
    protected void build(Function function) {
        function.addLine(announce(teamName(team),
                text(" TEAM VICTORY HAS BEEN ACHIEVED! 3 MINUTES UNTIL THE FINAL DEATHMATCH", TextColor.LIGHT_PURPLE)));
        function.addLine(subtitle("has been achieved!"));
        function.addLine(title(team.upper() + " team victory"));
        function.addLine(call(FunctionPath.VICTORY));
    }
}
