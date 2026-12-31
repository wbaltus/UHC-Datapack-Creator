package uhc.functions.util;

import uhc.arguments.coordinate.Vec3;
import uhc.arguments.entity.Entity;
import uhc.arguments.entity.EntityAnchor;
import uhc.arguments.entity.SelectorArgumentsBuilder;
import uhc.arguments.entity.SortOrder;
import uhc.arguments.particle.ParticleArgument;
import uhc.arguments.particle.ParticleArgumentBuilder;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ParticleCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.BuildableNBT;
import uhc.data.nbt.item.ItemNBT;
import uhc.data.nbt.tags.CompoundTag;
import uhc.functions.GeneratedFunction;
import uhc.functions.support.Items;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.item.ColorableItem;
import uhc.resource.item.DynamicItem;
import uhc.resource.particle.ParticleId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.self;

/**
 * Shows particles in the direction of a teammate when a player holds the bundle of the team.
 */
public class LocateTeammateFunction extends GeneratedFunction {

    /** The number of particles, with one block between them. */
    private static final int PARTICLES = 3;

    public LocateTeammateFunction() {
        super(FunctionPath.LOCATE_TEAMMATE, "Utility: Locate Teammate");
    }

    @Override
    protected void build(Function function) {
        for (TeamData team : TeamRegistry.ALL) {
            final Entity teammate = everyone(teammate(team));
            final Entity randomTeammate = everyone(teammate(team).limit(1).sort(SortOrder.RANDOM));
            final ParticleArgument dust = ParticleArgument.create(ParticleId.DUST,
                    ParticleArgumentBuilder.create().color(team.getRgb()).scale(1));

            for (int distance = 1; distance <= PARTICLES; distance++) {
                function.addLine(ExecuteCommand.create()
                        .as(everyone(args().team(team.name()).nbt(holdsBundle(team))))
                        .at(self())
                        .ifEntity(teammate)
                        .facingEntity(randomTeammate, EntityAnchor.EYES)
                        .positioned(Vec3.relative(0, 1, 0))
                        .positioned(Vec3.local(0, 0, distance))
                        .run(ParticleCommand.create(dust)
                                .pos(Vec3.relative(0, 0, 0))
                                .delta(Vec3.absolute(0, 0, 0))
                                .speed(0)
                                .count(1)
                                .display(ParticleCommand.DisplayType.NORMAL)
                                .viewers(self())));
            }
        }
    }

    /** Every player on the team, except the one that is looking. */
    private SelectorArgumentsBuilder teammate(TeamData team) {
        return args().team(team.name()).distance("0.1..").gamemode(GameModeId.SPECTATOR, true);
    }

    private BuildableNBT holdsBundle(TeamData team) {
        final CompoundTag item = ItemNBT.matching(DynamicItem.color(team.getDyeColor(), ColorableItem.BUNDLE))
                .add(Items.locateTeammate())
                .build();
        item.setName("SelectedItem");
        return () -> CompoundTag.create().put(item);
    }
}
