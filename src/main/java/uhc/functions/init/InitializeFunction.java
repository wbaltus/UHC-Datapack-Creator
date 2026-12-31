package uhc.functions.init;

import uhc.arguments.block.Block;
import uhc.arguments.block.BlockPos;
import uhc.arguments.coordinate.Vec3;
import uhc.command.commands.BossbarCommand;
import uhc.command.commands.DifficultyCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.FillCommand;
import uhc.command.commands.GameModeCommand;
import uhc.command.commands.GameRuleCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.command.commands.SetBlockCommand;
import uhc.command.commands.SetWorldSpawnCommand;
import uhc.command.commands.SummonCommand;
import uhc.command.commands.TeamCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.blockentity.SignNBT;
import uhc.data.nbt.blockentity.state.FacingBlockState;
import uhc.data.nbt.blockentity.state.WaterloggedState;
import uhc.data.nbt.entity.projectiles.FireworkRocketNBT;
import uhc.data.nbt.item.components.FireworksComponent;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.control_points.ControlPointData;
import uhc.game.control_points.ControlPointRegistry;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.block.BlockId;
import uhc.resource.block.DynamicBlock;
import uhc.resource.block.WoodBlock;
import uhc.resource.block.WoodType;
import uhc.resource.entity.EntityId;
import uhc.resource.gameplay.DifficultyId;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.gameplay.GameRuleId;
import uhc.resource.world.DimensionId;
import uhc.score.DisplaySlot;
import uhc.score.ScoreboardObjective;
import uhc.score.ScoreboardObjectiveId;
import uhc.score.ScoreboardObjectives;
import uhc.text.ClickEvent;
import uhc.text.TextComponent;

/**
 * Prepares a new world: the game rules, the scoreboard, the teams and the spawn platform.
 * <p>This function has to be run once in a new world.</p>
 */
public class InitializeFunction extends GeneratedFunction {

    private static final BlockPos SPAWN = BlockPos.absolute(0, 221, 0);

    private static final int WHITE = 0xFFFFFF;

    public InitializeFunction() {
        super(FunctionPath.INITIALIZE, "Initialization: World Setup");
    }

    @Override
    protected void build(Function function) {
        setGameRules(function);
        addScoreboard(function);
        addTeams(function);
        buildSpawn(function);
        if (GameOptions.CONTROL_POINTS) {
            addBossbars(function);
        }
    }

    private void setGameRules(Function function) {
        function.addComment("Game rules");
        for (DimensionId dimension : DimensionId.values()) {
            function.addLine(ExecuteCommand.create().in(dimension)
                    .run(GameRuleCommand.set(GameRuleId.NATURAL_HEALTH_REGENERATION, false)));
        }
        function.addLine(GameRuleCommand.set(GameRuleId.IMMEDIATE_RESPAWN, true));
        function.addLine(GameRuleCommand.set(GameRuleId.SPAWN_PATROLS, false));
        function.addLine(GameRuleCommand.set(GameRuleId.SPAWN_MOBS, false));
        function.addLine(GameRuleCommand.set(GameRuleId.ADVANCE_WEATHER, false));
        function.addLine(GameRuleCommand.set(GameRuleId.RESPAWN_RADIUS, 0));
        function.addLine(DifficultyCommand.create().difficulty(DifficultyId.HARD));
        function.addLine(GameModeCommand.ofDefault(GameModeId.ADVENTURE));
        function.addLine(SetWorldSpawnCommand.create().pos(SPAWN));
    }

    private void addScoreboard(Function function) {
        function.addComment("Scoreboard");
        for (ScoreboardObjective objective : ScoreboardObjectives.getActive()) {
            function.addLine(ScoreboardCommand.addObjective(objective));
        }
        function.addLine(ScoreboardCommand.setDisplay(DisplaySlot.BELOW_NAME, ScoreboardObjectiveId.HEARTS));
        function.addLine(ScoreboardCommand.setDisplay(DisplaySlot.LIST, ScoreboardObjectiveId.HEARTS));
    }

    private void addTeams(Function function) {
        function.addComment("Teams");
        for (TeamData team : TeamRegistry.ALL) {
            function.addAll(TeamCommand.initialize(team));
        }
    }

    private void buildSpawn(Function function) {
        function.addComment("Spawn platform");
        function.addLine(ExecuteCommand.create().in(DimensionId.OVERWORLD)
                .run(FillCommand.create(BlockPos.absolute(-6, 220, -6), BlockPos.absolute(6, 226, 6), Block.create(BlockId.BARRIER))));
        function.addLine(ExecuteCommand.create().in(DimensionId.OVERWORLD)
                .run(FillCommand.create(BlockPos.absolute(-5, 221, -5), BlockPos.absolute(5, 226, 5), Block.create(BlockId.AIR))));
        function.addLine(ExecuteCommand.create().in(DimensionId.OVERWORLD)
                .run(SetBlockCommand.create(BlockPos.absolute(0, 222, -5), createMemorialSign())));
    }

    /** Clicking the sign launches fireworks. */
    private Block createMemorialSign() {
        final SummonCommand fireworks = SummonCommand.entity(EntityId.FIREWORK_ROCKET, Vec3.relative(0, 0, 0),
                FireworkRocketNBT.create()
                        .glowing(true)
                        .lifeTime(20)
                        .life(0)
                        .fireworksItem(FireworksComponent.create()
                                .flightDuration(1)
                                .addExplosion(FireworksComponent.Explosion.create()
                                        .shape(FireworksComponent.FireworkShape.STAR)
                                        .color(WHITE))));

        return Block.create(DynamicBlock.wood(WoodType.CHERRY, WoodBlock.WALL_SIGN))
                .withState(FacingBlockState.SOUTH)
                .withState(WaterloggedState.of(false))
                .withData(SignNBT.create()
                        .waxed(false)
                        .frontText(SignNBT.SignSideNBT.create().messages(
                                TextComponent.text("In remembrance").click(ClickEvent.runCommand(fireworks)),
                                TextComponent.text("of our"),
                                TextComponent.text("Command Center"),
                                TextComponent.text("2014-2025")))
                        .backText(SignNBT.SignSideNBT.create().messages(
                                TextComponent.text("You have"),
                                TextComponent.text("angered"),
                                TextComponent.text("the Gods!"))));
    }

    private void addBossbars(Function function) {
        function.addComment("Bossbars of the control points");
        for (ControlPointData controlPoint : ControlPointRegistry.getActivePoints()) {
            function.addAll(BossbarCommand.initialize(controlPoint.getBossbar()));
        }
    }
}
