package uhc.game.control_points;

import uhc.arguments.block.BlockPos;
import uhc.game.bossbar.BossbarData;
import uhc.resource.bossbar.BossbarId;
import uhc.resource.bossbar.BossbarStyle;
import uhc.resource.tag.EntityTag;
import uhc.resource.world.BiomeId;
import uhc.resource.world.DimensionId;
import uhc.text.TextComponent;

import java.util.Objects;

/**
 * A control point.
 */
public final class ControlPointData {

    private final int id;
    private final int max;
    private final int rate;
    private final BlockPos pos;
    private final BiomeId biome;

    /**
     * @param id    the number of the control point, starting at 1.
     * @param max   the score to win the game.
     * @param rate  the points per second.
     * @param pos   the position of the beacon.
     * @param biome the biome, which determines the building.
     */
    public ControlPointData(int id, int max, int rate, BlockPos pos, BiomeId biome) {
        if (id < 1) {
            throw new IllegalArgumentException("Control Point Error: The ID must be 1 or higher, but is " + id + ".");
        }
        this.id = id;
        this.max = max;
        this.rate = rate;
        this.pos = Objects.requireNonNull(pos, "Control Point Error: BlockPos cannot be null.");
        this.biome = Objects.requireNonNull(biome, "Control Point Error: BiomeId cannot be null.");
    }

    /** @return the tag of the entity that marks this control point. */
    public EntityTag name() {
        return EntityTag.indexed(EntityTag.CP, id);
    }

    /** @return the location for players, for example "328, 85, 11 (Overworld)". */
    public String location() {
        return pos.title() + " (" + getDimension().title() + ")";
    }

    /** @return the bossbar, which announces every point except the first as "soon". */
    public BossbarData getBossbar() {
        final String title = "CP" + id + (id == 1 ? "" : " soon") + ": " + location();
        return BossbarData.builder(BossbarId.of("cp" + id), TextComponent.text(title))
                .max(max)
                .style(BossbarStyle.PROGRESS)
                .build();
    }

    /** @return the resource location of the building. */
    public String getStructure() {
        return ControlPointStructure.forBiome(biome).getResourceLocation();
    }

    public int getId() { return id; }
    public int getMax() { return max; }
    public int getRate() { return rate; }
    public BlockPos getPos() { return pos; }
    public BiomeId getBiome() { return biome; }
    public DimensionId getDimension() { return biome.getDimension(); }

    @Override
    public String toString() {
        return "ControlPointData[id=" + id + ", location=" + location() + ", biome=" + biome + "]";
    }
}
