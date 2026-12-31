package uhc.plugin.feature;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.loot.LootTable;
import uhc.core.rules.WorldSize;
import uhc.plugin.Game;
import uhc.plugin.Messages;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

/** Spreads chests with loot over the world. */
public final class CarePackages {

    private static final int MINIMUM_DISTANCE = 10;
    /** How often a new place is tried for a chest that would be in water, lava or fire. */
    private static final int ATTEMPTS = 20;

    /** A column in the world. */
    record Column(int x, int z) {}

    private final Game game;

    public CarePackages(Game game) {
        this.game = game;
    }

    public void drop() {
        final WorldSize size = game.community().worldSize();
        Messages.longTitle(size.carePackages() + " Care Packages!",
                Component.text("To be found at ±" + size.carePackageSpread() + " blocks", NamedTextColor.LIGHT_PURPLE));
        final List<Column> used = new ArrayList<>();
        final List<CompletableFuture<Void>> chests = new ArrayList<>();
        for (int i = 0; i < size.carePackages(); i++) {
            chests.add(place(used, size.carePackageSpread(), ATTEMPTS));
        }
        CompletableFuture.allOf(chests.toArray(CompletableFuture[]::new)).whenComplete((nothing, error) -> {
            if (error == null) {
                game.plugin().getLogger().info("Placed " + chests.size() + " care packages.");
            } else {
                game.plugin().getLogger().log(Level.SEVERE, "Not all care packages could be placed.", error);
            }
        });
    }

    /** Places one chest as soon as that part of the world is loaded, so that the server does not have to wait. */
    private CompletableFuture<Void> place(List<Column> used, int range, int attempts) {
        final Column column = choose(used, range);
        used.add(column);
        final World world = game.overworld();
        return world.getChunkAtAsync(column.x() >> 4, column.z() >> 4).thenCompose(chunk -> {
            final Block ground = world.getHighestBlockAt(column.x(), column.z(), HeightMap.MOTION_BLOCKING);
            if (attempts > 1 && (ground.isLiquid() || Tag.FIRE.isTagged(ground.getRelative(BlockFace.UP).getType()))) {
                return place(used, range, attempts - 1);
            }
            fill(ground.getRelative(BlockFace.UP));
            return CompletableFuture.completedFuture(null);
        });
    }

    static Column choose(List<Column> used, int range) {
        final ThreadLocalRandom random = ThreadLocalRandom.current();
        while (true) {
            final Column column = new Column(random.nextInt(-range, range + 1), random.nextInt(-range, range + 1));
            if (used.stream().allMatch(other -> Math.hypot(other.x() - column.x(), other.z() - column.z()) >= MINIMUM_DISTANCE)) {
                return column;
            }
        }
    }

    private static void fill(Block block) {
        block.setType(Material.CHEST);
        if (block.getState() instanceof Chest chest) {
            final LootTable loot = Bukkit.getLootTable(new NamespacedKey("uhc", "supply_drop"));
            chest.setLootTable(loot);
            chest.customName(Component.text("Care Package"));
            chest.update(true);
        }
    }
}
