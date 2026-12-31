package uhc.functions.startup;

import uhc.arguments.block.Block;
import uhc.arguments.data.DataPath;
import uhc.arguments.entity.Entity;
import uhc.arguments.entity.TargetSelector;
import uhc.arguments.item.SingleItemStack;
import uhc.arguments.time.VariableGameTime;
import uhc.command.commands.AttributeCommand;
import uhc.command.commands.BossbarCommand;
import uhc.command.commands.DataCommand;
import uhc.command.commands.EffectCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ForceLoadCommand;
import uhc.command.commands.GameModeCommand;
import uhc.command.commands.GameRuleCommand;
import uhc.command.commands.KillCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.command.commands.SetBlockCommand;
import uhc.command.commands.SummonCommand;
import uhc.command.commands.TagCommand;
import uhc.command.commands.TeamCommand;
import uhc.command.commands.TimeCommand;
import uhc.command.commands.WorldBorderCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.blockentity.JukeboxNBT;
import uhc.data.nbt.blockentity.state.HasRecordState;
import uhc.data.nbt.entity.other.MarkerNBT;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.GameRules;
import uhc.game.GameSession;
import uhc.game.bossbar.BossbarData;
import uhc.game.control_points.ControlPointConfig;
import uhc.game.control_points.ControlPointData;
import uhc.game.control_points.ControlPointRegistry;
import uhc.game.control_points.Perk;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.game.world.WorldData;
import uhc.resource.attribute.AttributeId;
import uhc.resource.block.BlockId;
import uhc.resource.color.BossbarColor;
import uhc.resource.data.DataPathId;
import uhc.resource.entity.EntityId;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.gameplay.GameRuleId;
import uhc.resource.item.ItemId;
import uhc.resource.tag.EntityTag;
import uhc.resource.world.DimensionId;
import uhc.score.ScoreHolder;
import uhc.score.ScoreboardObjectiveId;
import uhc.text.TextComponent;

import static uhc.core.Constants.admin;
import static uhc.core.Constants.minutesToSeconds;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entity;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.self;

/**
 * Resets everything of a previous game, so that a new game can be prepared.
 */
public class DeveloperModeFunction extends GeneratedFunction {

    /** Minutes until the first night, shown in the sidebar. */
    private static final int NIGHT_MINUTES = 10;

    public DeveloperModeFunction() {
        super(FunctionPath.DEVELOPER_MODE, "Startup: Developer Mode");
    }

    @Override
    protected void build(Function function) {
        resetWorld(function);
        resetPlayers(function);
        startPreparation(function);
        if (GameOptions.CARE_PACKAGES) {
            function.addComment("Care packages");
            setSidebarTime(function, ScoreHolder.CARE_PACKAGES, GameRules.CARE_PACKAGE_MINUTES);
            function.addLine(TagCommand.remove(admin, EntityTag.CARE_PACKAGES_DROPPED));
        }
        if (GameOptions.CONTROL_POINTS) {
            resetControlPoints(function);
        }
        if (GameOptions.TRAITOR_FACTION) {
            function.addComment("Traitors");
            setSidebarTime(function, ScoreHolder.TRAITOR_FACTION, GameRules.TRAITOR_MINUTES);
            function.addLine(TagCommand.remove(everyone(), EntityTag.TRAITOR));
            function.addLine(TagCommand.remove(everyone(), EntityTag.DONT_MAKE_TRAITOR));
            function.addLine(TagCommand.remove(admin, EntityTag.TRAITORS_ASSIGNED));
        }
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            function.addLine(ScoreboardCommand.setScore(everyone(), ScoreboardObjectiveId.IS_KILLER, 0));
        }
    }

    private void resetWorld(Function function) {
        function.addComment("The admin entity, which holds the scores of the game");
        function.addLine(ForceLoadCommand.remove(WorldData.SPAWN_COLUMN));
        function.addLine(ForceLoadCommand.add(WorldData.SPAWN_COLUMN));
        function.addLine(KillCommand.targets(admin));
        function.addLine(SummonCommand.entity(EntityId.MARKER, WorldData.SPAWN_BOTTOM,
                MarkerNBT.create().customName(TextComponent.text("Admin"))));

        function.addComment("World");
        function.addLine(TimeCommand.set(VariableGameTime.tick(0)));
        function.addLine(GameRuleCommand.set(GameRuleId.COMMAND_BLOCK_OUTPUT, true));
        function.addLine(GameRuleCommand.set(GameRuleId.ADVANCE_TIME, false));
        function.addLine(GameRuleCommand.set(GameRuleId.KEEP_INVENTORY, true));
        function.addLine(GameRuleCommand.set(GameRuleId.SPAWN_MOBS, false));
        function.addLine(GameRuleCommand.set(GameRuleId.BLOCK_DROPS, false));
        function.addLine(GameRuleCommand.set(GameRuleId.DROWNING_DAMAGE, false));
        function.addLine(GameRuleCommand.set(GameRuleId.FALL_DAMAGE, false));
        function.addLine(GameRuleCommand.set(GameRuleId.FIRE_DAMAGE, false));
        function.addLine(GameRuleCommand.set(GameRuleId.SEND_COMMAND_FEEDBACK, true));
        function.addLine(GameRuleCommand.set(GameRuleId.IMMEDIATE_RESPAWN, true));
        function.addLine(GameRuleCommand.set(GameRuleId.RAIDS, false));
        function.addLine(GameRuleCommand.set(GameRuleId.SPAWN_PHANTOMS, false));
        function.addLine(WorldBorderCommand.set(WorldData.getWorldDiameter()));
        function.addLine(ExecuteCommand.create().in(DimensionId.OVERWORLD)
                .run(SetBlockCommand.create(GameSession.current().getStartPosition(),
                        Block.create(BlockId.JUKEBOX)
                                .withState(HasRecordState.of(true))
                                .withData(JukeboxNBT.create()
                                        .recordItem(SingleItemStack.create(ItemId.MUSIC_DISC_STAL, 1))))));
    }

    private void resetPlayers(Function function) {
        function.addComment("Scores");
        function.addLine(ScoreboardCommand.reset(Entity.ofSelector(TargetSelector.ALL_ENTITIES)));
        function.addLine(ScoreboardCommand.setScore(admin, ScoreboardObjectiveId.MIN_HEALTH, 20));
        function.addLine(ScoreboardCommand.setScore(admin, ScoreboardObjectiveId.VICTORY, 1));
        for (int i = 0; i < 4; i++) {
            function.addLine(ExecuteCommand.create().as(everyone())
                    .storeResultScore(self(), ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.COLLAR_CHECK, i))
                    .run(DataCommand.get(self(), DataPath.createWithIndex(DataPathId.UUID, i))));
        }
        function.addLine(call(FunctionPath.DISPLAY_RANK));
        setSidebarTime(function, ScoreHolder.NIGHT_TIME, NIGHT_MINUTES);

        function.addComment("Tags");
        function.addLine(TagCommand.remove(everyone(), EntityTag.IRON_MAN_CANDIDATE));
        function.addLine(TagCommand.remove(everyone(), EntityTag.IRON_MAN));
        function.addLine(TagCommand.remove(everyone(), EntityTag.RESPAWN));
        function.addLine(TagCommand.remove(admin, EntityTag.RESPAWN_DISABLED));
        function.addLine(TagCommand.remove(admin, EntityTag.GAME_STARTED));

        function.addComment("Teams and attributes");
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(TeamCommand.empty(team));
        }
        function.addLine(ExecuteCommand.create().as(everyone())
                .run(AttributeCommand.setBase(self(), AttributeId.SCALE, 1)));
        function.addLine(ExecuteCommand.create().as(everyone())
                .run(AttributeCommand.setBase(self(), AttributeId.WAYPOINT_TRANSMIT_RANGE, 0)));
    }

    private void startPreparation(Function function) {
        function.addComment("Prepare the next game");
        function.addLine(GameModeCommand.of(GameModeId.CREATIVE, self()));
        function.addLine(call(FunctionPath.CLEAR_SCHEDULE));
        function.addLine(EffectCommand.clear(everyone()));
        function.addLine(call(FunctionPath.START_POTIONS));
        function.addLine(call(FunctionPath.TIMER_DEVELOPER_20));
    }

    private void resetControlPoints(Function function) {
        function.addComment("Control points");
        for (int i = 1; i <= ControlPointConfig.AMOUNT; i++) {
            for (TeamData team : TeamRegistry.ALL) {
                function.addLine(ScoreboardCommand.setScore(team.scoreHolder(), ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.ON_CP, i), 0));
                function.addLine(ScoreboardCommand.setScore(team.scoreHolder(), ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.PREV_CP, i), 0));
                function.addLine(ScoreboardCommand.reset(team.entity(), ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.CONTROL_POINT, i)));
            }
            function.addLine(ScoreboardCommand.setScore(admin, ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.DISPLAY_CP, i), 0));
            function.addLine(ScoreboardCommand.setScore(admin, ScoreboardObjectiveId.indexed(ScoreboardObjectiveId.COLOR_CP, i), -1));
            function.addLine(TagCommand.remove(admin, EntityTag.indexed(EntityTag.CONTROL_POINT_ENABLED, i)));
        }
        function.addLine(ScoreboardCommand.setScore(everyone(), ScoreboardObjectiveId.RECEIVED_PERK, 0));
        function.addLine(TagCommand.remove(admin, EntityTag.CONTROL_POINT_CAPTURED));

        function.addComment("Control point scores in the sidebar, in the color of the team");
        function.addLine(ScoreboardCommand.reset(ScoreHolder.SOLO.entity(), ScoreboardObjectiveId.CP_SCORE));
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ScoreboardCommand.reset(team.entity(), ScoreboardObjectiveId.CP_SCORE));
            function.addLine(TeamCommand.join(team).members(team.entity()));
        }
        for (Perk perk : Perk.ALL) {
            function.addLine(ScoreboardCommand.setScore(ScoreHolder.of(perk).entity(), ScoreboardObjectiveId.CP_SCORE, perk.score()));
        }
        function.addLine(ScoreboardCommand.setScore(ScoreHolder.TIME_VICTORY.entity(), ScoreboardObjectiveId.CP_SCORE, ControlPointConfig.MAX_SCORE));
        setSidebarTime(function, ScoreHolder.CONTROL_POINTS, GameRules.CONTROL_POINT_MINUTES);

        function.addComment("Control point buildings and bossbars");
        function.addLine(call(FunctionPath.SPAWN_CONTROL_POINTS));
        for (ControlPointData controlPoint : ControlPointRegistry.getActivePoints()) {
            final BossbarData bossbar = controlPoint.getBossbar();
            function.addLine(BossbarCommand.set(bossbar.getId()).color(BossbarColor.WHITE));
            function.addLine(BossbarCommand.set(bossbar.getId()).visible(false));
            function.addLine(BossbarCommand.set(bossbar.getId()).targets(everyone()));
            function.addLine(BossbarCommand.set(bossbar.getId()).name(bossbar.getName()));
            function.addLine(BossbarCommand.set(bossbar.getId()).value(0));
            function.addLine(KillCommand.targets(entity(args().tag(controlPoint.name()))));
        }
    }

    /** Shows in the sidebar at which time something happens. */
    private void setSidebarTime(Function function, ScoreHolder name, int minutes) {
        function.addLine(ScoreboardCommand.setScore(name.entity(), ScoreboardObjectiveId.REAL_TIME, minutesToSeconds(minutes)));
    }
}
