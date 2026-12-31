package uhc.functions.control_point;

import uhc.arguments.block.Block;
import uhc.arguments.block.BlockPos;
import uhc.command.commands.BossbarCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.FillCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.command.commands.SetBlockCommand;
import uhc.command.commands.WaypointCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.control_points.ControlPointData;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.block.BlockId;
import uhc.resource.block.ColorableBlock;
import uhc.resource.block.DynamicBlock;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entity;

/**
 * Shows the color of the leading team on the bossbar, the locator bar and the beacon.
 */
public class ControlPointVisualsFunction extends GeneratedFunction {

    private final ControlPointData controlPoint;

    public ControlPointVisualsFunction(ControlPointData controlPoint) {
        super(FunctionPath.indexed(FunctionPath.CONTROL_POINT_VISUALS, controlPoint.getId()), "Control Point: Visuals of Control Point " + controlPoint.getId());
        this.controlPoint = controlPoint;
    }

    @Override
    protected void build(Function function) {
        final BlockPos pos = controlPoint.getPos();
        function.addLine(ExecuteCommand.create()
                .storeBossbar(ExecuteCommand.StoreType.RESULT, controlPoint.getBossbar(), ExecuteCommand.BossbarValueType.VALUE)
                .run(ScoreboardCommand.getScore(admin, indexed(ScoreboardObjectiveId.DISPLAY_CP))));
        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(isLeading(team).run(BossbarCommand.set(controlPoint.getBossbar().getId()).color(team.getBossbarColor())));
            function.addLine(isLeading(team).run(WaypointCommand.create(entity(args().tag(controlPoint.name()))).color(team.getTextColor())));
            function.addLine(isLeading(team).in(controlPoint.getDimension())
                    .run(SetBlockCommand.create(pos.getPosRelative(0, 1, 0),
                                    Block.create(DynamicBlock.color(team.getDyeColor(), ColorableBlock.STAINED_GLASS)))
                            .mode(SetBlockCommand.SetMode.REPLACE)));
        }

        function.addComment("Repair the beacon");
        function.addLine(ExecuteCommand.create().in(controlPoint.getDimension())
                .run(FillCommand.create(pos.getPosRelative(-1, -1, -1), pos.getPosRelative(1, -1, 1), Block.create(BlockId.EMERALD_BLOCK))));
        function.addLine(ExecuteCommand.create().in(controlPoint.getDimension())
                .run(SetBlockCommand.create(pos, Block.create(BlockId.BEACON))));
        function.addLine(ExecuteCommand.create().in(controlPoint.getDimension())
                .run(call(FunctionPath.indexed(FunctionPath.PROTECT_BEACON, controlPoint.getId()))));
    }

    private ExecuteCommand isLeading(TeamData team) {
        return ExecuteCommand.create().ifScore(admin, indexed(ScoreboardObjectiveId.COLOR_CP), Range.exact(team.getId()));
    }

    private ScoreboardObjectiveId indexed(ScoreboardObjectiveId objective) {
        return ScoreboardObjectiveId.indexed(objective, controlPoint.getId());
    }
}
