package uhc.functions.startup;

import uhc.arguments.entity.Entity;
import uhc.command.commands.TeamCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.player.PlayerData;
import uhc.game.team.TeamRegistry;

import java.util.List;

/**
 * Puts the players on the teams that were made by the team generator.
 */
public class TeamsFunction extends GeneratedFunction {

    private final List<List<PlayerData>> teams;

    public TeamsFunction(List<List<PlayerData>> teams) {
        super(FunctionPath.TEAMS, "Startup: Generated Teams");
        this.teams = teams;
    }

    @Override
    protected void build(Function function) {
        if (teams.size() > TeamRegistry.ALL.size()) {
            throw new IllegalStateException("There are " + teams.size() + " teams, but only " + TeamRegistry.ALL.size() + " colors.");
        }
        for (int i = 0; i < teams.size(); i++) {
            for (PlayerData player : teams.get(i)) {
                function.addLine(TeamCommand.join(TeamRegistry.ALL.get(i)).members(Entity.ofName(player.getName())));
            }
        }
    }
}
