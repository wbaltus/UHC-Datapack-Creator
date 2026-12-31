package uhc.core.data;

import java.util.Locale;
import java.util.Set;

/** The buildings of a control point, and the biomes in which they are used. */
public enum Building {
    CAVE("dripstone_caves", "lush_caves", "deep_dark"),
    DESERT("desert", "badlands", "eroded_badlands", "wooded_badlands"),
    JUNGLE("jungle", "bamboo_jungle", "sparse_jungle"),
    MOUNTAIN("windswept_gravelly_hills", "windswept_hills", "grove", "stony_peaks", "stony_shore", "meadow"),
    NATURE_OAK("forest", "flower_forest", "sunflower_plains", "windswept_forest"),
    NATURE_SPRUCE("taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga"),
    NATURE_DARK("dark_forest"),
    NATURE_BIRCH("birch_forest", "old_growth_birch_forest"),
    NATURE_ACACIA("savanna", "savanna_plateau", "windswept_savanna"),
    NATURE_CHERRY("cherry_grove"),
    NETHER("basalt_deltas", "nether_wastes", "warped_forest", "crimson_forest", "soul_sand_valley"),
    SWAMP("swamp", "mangrove_swamp"),
    WATER("river", "ocean", "cold_ocean", "deep_ocean", "warm_ocean", "lukewarm_ocean", "deep_cold_ocean", "deep_lukewarm_ocean"),
    SNOW("frozen_ocean", "ice_spikes", "snowy_beach", "snowy_taiga", "frozen_peaks", "frozen_river", "snowy_plains",
            "snowy_slopes", "deep_frozen_ocean", "jagged_peaks"),
    /** Used in every other biome. */
    LEGACY;

    private final Set<String> biomes;

    Building(String... biomes) {
        this.biomes = Set.of(biomes);
    }

    public static Building forBiome(String biome) {
        for (Building building : values()) {
            if (building.biomes.contains(biome)) {
                return building;
            }
        }
        return LEGACY;
    }

    /** @return the name of the structure in the bundled datapack. */
    public String structure() {
        return "control_point_" + name().toLowerCase(Locale.ROOT);
    }
}
