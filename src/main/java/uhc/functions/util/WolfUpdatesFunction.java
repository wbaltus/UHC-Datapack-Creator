package uhc.functions.util;

import uhc.arguments.data.DataPath;
import uhc.arguments.data.DataValue;
import uhc.arguments.entity.Entity;
import uhc.arguments.entity.SortOrder;
import uhc.command.commands.AttributeCommand;
import uhc.command.commands.DataCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.KillCommand;
import uhc.command.commands.SummonCommand;
import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.attribute.AttributeId;
import uhc.resource.data.DataPathId;
import uhc.resource.entity.EntityId;
import uhc.resource.tag.EntityTag;
import uhc.score.ComparatorType;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Entities.randomPlayer;
import static uhc.functions.support.Entities.self;

/**
 * Gives wolves the color and health of a team, and turns puppies into dolphins.
 */
public class WolfUpdatesFunction extends GeneratedFunction {

    /** Minecraft stores the ID of a player in four numbers. */
    private static final int UUID_PARTS = 4;

    public WolfUpdatesFunction() {
        super(FunctionPath.WOLF_UPDATES, "Utility: Wolves");
    }

    @Override
    protected void build(Function function) {
        function.addComment("Compare the owner of every wolf with the players");
        final Entity wolves = entities(args().type(EntityId.WOLF));
        for (int i = 0; i < UUID_PARTS; i++) {
            function.addLine(ExecuteCommand.create().as(wolves)
                    .storeResultScore(self(), collarCheck(i))
                    .run(DataCommand.get(self(), DataPath.createWithIndex(DataPathId.OWNER, i))));
        }
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ownedBy(wolves, randomPlayer(args().team(team.name())))
                    .run(setCollar(team.getCollarColor())));
        }
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            function.addLine(TagCommand.add(everyone(args().team(false)), EntityTag.COLLAR_CHECK));
            function.addLine(ownedBy(wolves, player(args().tag(EntityTag.COLLAR_CHECK))).run(setCollar(0)));
            function.addLine(TagCommand.remove(everyone(args().tag(EntityTag.COLLAR_CHECK)), EntityTag.COLLAR_CHECK));
        }

        function.addComment("Puppies have a negative age");
        final Entity puppy = entities(args().type(EntityId.WOLF).score(ScoreboardObjectiveId.WOLF_AGE, Range.max(-1)));
        function.addLine(ExecuteCommand.create()
                .as(entities(args().limit(1).type(EntityId.WOLF).sort(SortOrder.RANDOM)))
                .storeResultScore(self(), ScoreboardObjectiveId.WOLF_AGE)
                .run(DataCommand.get(self(), DataPath.create(DataPathId.AGE))));
        function.addLine(ExecuteCommand.create().at(puppy).run(SummonCommand.entity(EntityId.DOLPHIN)));
        function.addLine(ExecuteCommand.create().as(puppy).run(KillCommand.targets(self())));

        function.addComment("Tamed wolves have the health of a player");
        function.addLine(ExecuteCommand.create().as(wolves)
                .ifEntityData(self(), DataPath.create(DataPathId.OWNER))
                .run(AttributeCommand.setBase(self(), AttributeId.MAX_HEALTH, 20)));
    }

    private ScoreboardObjectiveId collarCheck(int part) {
        return ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.COLLAR_CHECK, part);
    }

    private ExecuteCommand ownedBy(Entity wolves, Entity owner) {
        final ExecuteCommand command = ExecuteCommand.create().as(wolves);
        for (int i = 0; i < UUID_PARTS; i++) {
            command.ifScore(self(), collarCheck(i), ComparatorType.EQUAL, owner, collarCheck(i));
        }
        return command;
    }

    private DataCommand setCollar(int color) {
        return DataCommand.setEntityValue(self(), DataPath.create(DataPathId.COLLAR_COLOR), DataValue.createByte((byte) color));
    }
}
