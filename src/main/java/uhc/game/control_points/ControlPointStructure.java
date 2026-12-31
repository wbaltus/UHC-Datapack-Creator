package uhc.game.control_points;

import uhc.core.DatapackConfig;
import uhc.resource.world.BiomeId;

import java.util.Locale;
import java.util.Set;

import static uhc.resource.world.BiomeId.*;

/**
 * The buildings of a control point and the biomes in which they are used.
 * Every building is a structure file in {@code generated/minecraft/structures}.
 */
public enum ControlPointStructure {
    CAVE(DRIPSTONE_CAVES, LUSH_CAVES, DEEP_DARK),
    DESERT(BiomeId.DESERT, BADLANDS, ERODED_BADLANDS, WOODED_BADLANDS),
    JUNGLE(BiomeId.JUNGLE, BAMBOO_JUNGLE, SPARSE_JUNGLE),
    MOUNTAIN(WINDSWEPT_GRAVELLY_HILLS, WINDSWEPT_HILLS, GROVE, STONY_PEAKS, STONY_SHORE, MEADOW),
    NATURE_OAK(FOREST, FLOWER_FOREST, SUNFLOWER_PLAINS, WINDSWEPT_FOREST),
    NATURE_SPRUCE(TAIGA, OLD_GROWTH_PINE_TAIGA, OLD_GROWTH_SPRUCE_TAIGA),
    NATURE_DARK(DARK_FOREST),
    NATURE_BIRCH(BIRCH_FOREST, OLD_GROWTH_BIRCH_FOREST),
    NATURE_ACACIA(SAVANNA, SAVANNA_PLATEAU, WINDSWEPT_SAVANNA),
    NATURE_CHERRY(CHERRY_GROVE),
    NETHER(BASALT_DELTAS, NETHER_WASTES, WARPED_FOREST, CRIMSON_FOREST, SOUL_SAND_VALLEY),
    SWAMP(BiomeId.SWAMP, MANGROVE_SWAMP),
    WATER(RIVER, OCEAN, COLD_OCEAN, DEEP_OCEAN, WARM_OCEAN, LUKEWARM_OCEAN, DEEP_COLD_OCEAN, DEEP_LUKEWARM_OCEAN),
    SNOW(FROZEN_OCEAN, ICE_SPIKES, SNOWY_BEACH, SNOWY_TAIGA, FROZEN_PEAKS, FROZEN_RIVER, SNOWY_PLAINS, SNOWY_SLOPES,
            DEEP_FROZEN_OCEAN, JAGGED_PEAKS),

    /** Used in every other biome. */
    LEGACY;

    private final Set<BiomeId> biomes;

    ControlPointStructure(BiomeId... biomes) {
        this.biomes = Set.of(biomes);
    }

    /** @return the building that fits in the biome. */
    public static ControlPointStructure forBiome(BiomeId biome) {
        for (ControlPointStructure structure : values()) {
            if (structure.biomes.contains(biome)) {
                return structure;
            }
        }
        return LEGACY;
    }

    public String getResourceLocation() {
        return DatapackConfig.MINECRAFT_NAMESPACE + ":control_point_" + name().toLowerCase(Locale.ROOT);
    }
}
