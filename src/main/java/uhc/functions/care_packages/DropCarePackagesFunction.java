package uhc.functions.care_packages;

import uhc.arguments.coordinate.Vec3;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.SpreadPlayersCommand;
import uhc.command.commands.SummonCommand;
import uhc.command.commands.TagCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.blockentity.ChestNBT;
import uhc.data.nbt.entity.dynamic_tiles.FallingBlockNBT;
import uhc.functions.GeneratedFunction;
import uhc.game.GameSession;
import uhc.game.care_packages.CarePackageConfig;
import uhc.game.world.WorldData;
import uhc.resource.block.BlockId;
import uhc.resource.color.TextColor;
import uhc.resource.entity.EntityId;
import uhc.resource.loot_table.LootTableId;
import uhc.resource.tag.EntityTag;
import uhc.resource.world.DimensionId;
import uhc.text.TextComponent;

import java.util.List;

import static uhc.core.Constants.admin;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;
import static uhc.functions.support.Messages.longTitles;
import static uhc.functions.support.Messages.normalTitles;
import static uhc.functions.support.Messages.subtitle;
import static uhc.functions.support.Messages.text;
import static uhc.functions.support.Messages.title;

/**
 * Drops chests with loot from the sky.
 */
public class DropCarePackagesFunction extends GeneratedFunction {

    public DropCarePackagesFunction() {
        super(FunctionPath.DROP_CAREPACKAGES, "Care Packages: Drop");
    }

    @Override
    protected void build(Function function) {
        final CarePackageConfig config = GameSession.current().getCarePackages();
        function.addLine(longTitles());
        function.addLine(subtitle(text("To be found at ±" + config.spread() + " blocks", TextColor.LIGHT_PURPLE)));
        function.addLine(title(config.amount() + " Care Packages!"));
        function.addLine(normalTitles());

        final SummonCommand chest = SummonCommand.entity(EntityId.FALLING_BLOCK,
                Vec3.absolute(0, CarePackageConfig.DROP_HEIGHT, 0),
                FallingBlockNBT.create()
                        .blockState(BlockId.CHEST)
                        .tileEntityData(ChestNBT.create()
                                .lootTable(LootTableId.SUPPLY_DROP)
                                .customName(TextComponent.text("Care Package")))
                        .time(1)
                        .tags(List.of(EntityTag.CARE_PACKAGE.getTagName())));
        for (int i = 0; i < config.amount(); i++) {
            function.addLine(ExecuteCommand.create().in(DimensionId.OVERWORLD).run(chest));
        }
        function.addLine(ExecuteCommand.create().in(DimensionId.OVERWORLD)
                .run(SpreadPlayersCommand.create(WorldData.CENTER, CarePackageConfig.MIN_DISTANCE, config.spread(), false,
                        entities(args().type(EntityId.FALLING_BLOCK).tag(EntityTag.CARE_PACKAGE)))));
        function.addLine(TagCommand.add(admin, EntityTag.CARE_PACKAGES_DROPPED));
    }
}
