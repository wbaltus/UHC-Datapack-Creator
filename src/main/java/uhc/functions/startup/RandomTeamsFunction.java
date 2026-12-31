package uhc.functions.startup;

import uhc.command.commands.TeamCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.randomPlayer;

/**
 * Fills every team with a number of random players.
 */
public class RandomTeamsFunction extends GeneratedFunction {

    /** The largest team size for which a function is made. */
    public static final int MAX_TEAM_SIZE = 8;

    private final int teamSize;

    public RandomTeamsFunction(int teamSize) {
        super(FunctionPath.indexed(FunctionPath.RANDOM_TEAMS, teamSize), "Startup: Random Teams of " + teamSize);
        this.teamSize = teamSize;
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(TeamCommand.join(team).members(randomPlayer(args().limit(teamSize).withoutTeam())));
        }
    }
}
