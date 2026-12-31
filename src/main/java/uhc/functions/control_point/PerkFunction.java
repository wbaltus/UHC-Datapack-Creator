package uhc.functions.control_point;

import uhc.arguments.coordinate.Vec3;
import uhc.arguments.entity.Entity;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.PlaySoundCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.control_points.Perk;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.color.TextColor;
import uhc.resource.sound.SoundSource;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.self;
import static uhc.functions.support.Entities.team;
import static uhc.functions.support.Messages.broadcast;
import static uhc.functions.support.Messages.teamName;
import static uhc.functions.support.Messages.text;

/**
 * Gives a perk to all players on the team of the player that runs it.
 */
public class PerkFunction extends GeneratedFunction {

    private final Perk perk;

    public PerkFunction(Perk perk) {
        super(FunctionPath.indexed(FunctionPath.PERK, perk.id()), "Control Point: Perk " + perk.id());
        this.perk = perk;
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            final Entity isOnTeam = self(args().team(team.name()));
            function.addLine(ExecuteCommand.create().ifEntity(isOnTeam).run(broadcast(
                    text("TEAM ", TextColor.LIGHT_PURPLE),
                    teamName(team),
                    text(" HAS REACHED", TextColor.LIGHT_PURPLE),
                    text(" PERK " + perk.id() + "!", TextColor.GOLD))));
            function.addLine(ExecuteCommand.create().ifEntity(isOnTeam)
                    .run(ScoreboardCommand.setScore(team(team), ScoreboardObjectiveId.RECEIVED_PERK, perk.id())));
            function.addLine(ExecuteCommand.create().ifEntity(isOnTeam).run(perk.reward().apply(team(team))));
        }
        function.addLine(PlaySoundCommand.create(perk.sound())
                .source(SoundSource.MASTER)
                .targets(everyone())
                .pos(Vec3.relative(0, 50, 0))
                .volume(100));
    }
}
