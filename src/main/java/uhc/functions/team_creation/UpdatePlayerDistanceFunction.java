package uhc.functions.team_creation;

import uhc.arguments.data.DataPath;
import uhc.arguments.entity.Entity;
import uhc.arguments.entity.SelectorArgumentsBuilder;
import uhc.command.commands.DataCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.command.commands.TagCommand;
import uhc.command.commands.TellrawCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameRules;
import uhc.resource.color.TextColor;
import uhc.resource.data.DataPathId;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.tag.EntityTag;
import uhc.score.OperationType;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;
import uhc.score.ScoreboardObjectives;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Entities.self;
import static uhc.functions.support.Messages.text;

/**
 * Handles a player that uses the horn to find a teammate.
 * <p>Only used with {@link GameOptions#TEAM_CREATION_IN_GAME}.</p>
 */
public class UpdatePlayerDistanceFunction extends GeneratedFunction {

    /** Commands cannot calculate a square root, so squares are compared. */
    private static final int MAX_SQUARE = GameRules.JOIN_DISTANCE * GameRules.JOIN_DISTANCE;

    public UpdatePlayerDistanceFunction() {
        super(FunctionPath.UPDATE_PLAYER_DISTANCE, "Team Creation: Player Distance");
    }

    @Override
    protected void build(Function function) {
        final Entity caller = player(args().withoutTeam().score(ScoreboardObjectiveId.TIMES_CALLED, Range.min(1)));
        function.addLine(TagCommand.add(caller, EntityTag.LOOKING_FOR_TEAM_MATE));
        calculateDistance(function, caller);

        final Entity callerWithTeam = player(args().score(ScoreboardObjectiveId.TIMES_CALLED, Range.min(1)).withTeam());
        function.addLine(ExecuteCommand.create().ifEntity(callerWithTeam)
                .run(warn(callerWithTeam, "You are already on a team! Don't be greedy!")));

        final Entity otherPlayer = player(args().tag(EntityTag.LOOKING_FOR_TEAM_MATE, true).gamemode(GameModeId.SPECTATOR, true));
        final Entity callerInRange = player(searching()
                .score(ScoreboardObjectiveId.DISTANCE, Range.max(MAX_SQUARE))
                .score(ScoreboardObjectiveId.IS_KILLER, 0)
                .withoutTeam());
        function.addLine(ExecuteCommand.create().ifEntity(callerInRange).at(callerInRange)
                .unlessScore(otherPlayer, ScoreboardObjectiveId.IS_KILLER, Range.exact(1))
                .run(call(FunctionPath.JOIN_TEAM)));

        final Entity callerTooFar = player(searching()
                .score(ScoreboardObjectiveId.DISTANCE, Range.min(MAX_SQUARE))
                .withoutTeam()
                .gamemode(GameModeId.SPECTATOR, true));
        function.addLine(ExecuteCommand.create().ifEntity(callerTooFar)
                .unlessScore(callerTooFar, ScoreboardObjectiveId.IS_KILLER, Range.exact(1))
                .run(warn(callerTooFar, "You need to be within " + GameRules.JOIN_DISTANCE + " blocks of a player without a team to form a team!")));

        final Entity killer = player(searching().score(ScoreboardObjectiveId.IS_KILLER, 1));
        function.addLine(ExecuteCommand.create().ifEntity(killer).run(warn(killer, "You are a killer! No team for you!")));
        function.addLine(ExecuteCommand.create().at(callerInRange)
                .ifScore(otherPlayer, ScoreboardObjectiveId.IS_KILLER, Range.exact(1))
                .run(warn(callerInRange, "Watch out! They are a killer!")));

        final Entity anyCaller = player(args().score(ScoreboardObjectiveId.TIMES_CALLED, Range.min(1)));
        function.addLine(TagCommand.remove(anyCaller, EntityTag.LOOKING_FOR_TEAM_MATE));
        function.addLine(ScoreboardCommand.reset(anyCaller, ScoreboardObjectiveId.TIMES_CALLED));
    }

    private SelectorArgumentsBuilder searching() {
        return args().tag(EntityTag.LOOKING_FOR_TEAM_MATE);
    }

    private TellrawCommand warn(Entity player, String message) {
        return TellrawCommand.create(player, text(message, TextColor.RED).bold(true));
    }

    /** Stores the square of the distance to the nearest player without a team: x² + y² + z². */
    private void calculateDistance(Function function, Entity caller) {
        function.addComment("Distance to the nearest player without a team");
        final Entity candidate = player(args().tag(EntityTag.LOOKING_FOR_TEAM_MATE, true).withoutTeam().gamemode(GameModeId.SPECTATOR, true));
        for (ScoreboardObjectives.Axis axis : ScoreboardObjectives.Axis.values()) {
            final ScoreboardObjectiveId position = axis.getPosition();
            final ScoreboardObjectiveId square = axis.getSquare();
            function.addLine(ExecuteCommand.create().as(everyone(args().withoutTeam()))
                    .storeResultScore(self(), position)
                    .run(DataCommand.get(self(), DataPath.createWithIndex(DataPathId.POS, axis.ordinal()))));
            function.addLine(ExecuteCommand.create().as(caller).at(caller)
                    .run(ScoreboardCommand.operation(self(), position, OperationType.SUBTRACTION, candidate, position)));
            function.addLine(ExecuteCommand.create().as(caller)
                    .run(ScoreboardCommand.operation(self(), square, OperationType.ASSIGNMENT, self(), position)));
            function.addLine(ExecuteCommand.create().as(caller)
                    .run(ScoreboardCommand.operation(self(), square, OperationType.MULTIPLICATION, self(), position)));
            function.addLine(ExecuteCommand.create().as(caller)
                    .run(ScoreboardCommand.operation(self(), ScoreboardObjectiveId.DISTANCE,
                            axis.ordinal() == 0 ? OperationType.ASSIGNMENT : OperationType.ADDITION, self(), square)));
        }
    }
}
