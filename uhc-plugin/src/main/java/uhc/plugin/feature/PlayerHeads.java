package uhc.plugin.feature;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Skull;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import uhc.plugin.Game;
import uhc.plugin.GameState.HeadPlace;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Puts the head of a player who is out of the match on a fence, at the place where they died. */
public final class PlayerHeads {

    private static final Material FENCE = Material.NETHER_BRICK_FENCE;
    /** A head on a block can look in this many directions. */
    private static final int DIRECTIONS = 16;
    /** How far from the place of death there may be room for the head. */
    private static final int SEARCH_RADIUS = 3;

    private final Game game;

    public PlayerHeads(Game game) {
        this.game = game;
    }

    /** Places the head. If there is no room, it drops as an item. */
    public void place(Player player, Location death) {
        final Optional<Block> place = findPlace(death);
        if (place.isEmpty()) {
            death.getWorld().dropItemNaturally(death, itemOf(player.getPlayerProfile()));
            return;
        }
        final Block fence = place.get();
        final boolean inWater = isSource(fence) && fence.getType() == Material.WATER;
        fence.setBlockData(FENCE.createBlockData(data -> ((Waterlogged) data).setWaterlogged(inWater)));

        final Block head = fence.getRelative(BlockFace.UP);
        head.setBlockData(Bukkit.createBlockData("minecraft:player_head[rotation=" + rotation(death.getYaw()) + "]"));
        if (head.getState() instanceof Skull skull) {
            skull.setProfile(ResolvableProfile.resolvableProfile(player.getPlayerProfile()));
            skull.update();
        }
        game.state().heads.add(new HeadPlace(fence.getWorld().getName(), fence.getX(), fence.getY(), fence.getZ()));
    }

    /** Removes the heads and fences of the last match, except those that a player has already taken. */
    public void removeAll() {
        for (HeadPlace place : game.state().heads) {
            final World world = Bukkit.getWorld(place.world());
            if (world == null) continue;
            world.getChunkAtAsync(place.x() >> 4, place.z() >> 4).thenRun(() -> remove(world.getBlockAt(place.x(), place.y(), place.z())));
        }
    }

    private static void remove(Block fence) {
        final Block head = fence.getRelative(BlockFace.UP);
        if (head.getType() == Material.PLAYER_HEAD) head.setType(Material.AIR);
        if (fence.getType() == FENCE) {
            final boolean inWater = fence.getBlockData() instanceof Waterlogged data && data.isWaterlogged();
            fence.setType(inWater ? Material.WATER : Material.AIR);
        }
    }

    /**
     * @param yaw the direction in which a player looks, in degrees.
     * @return the direction of a head on a block that looks the same way. Minecraft lets a head look at the player who places it,
     *         so it is turned around.
     */
    static int rotation(float yaw) {
        return Math.floorMod(Math.round((yaw + 180) * DIRECTIONS / 360), DIRECTIONS);
    }

    // ---- Finding room ----

    /** @return the block for the fence, with room for the head above it. */
    private Optional<Block> findPlace(Location death) {
        final Block start = surface(death);
        if (fits(start)) return Optional.of(start);
        // On a slab or carpet, the player is inside the block below
        final Block above = start.getRelative(BlockFace.UP);
        if (fits(above) && isSupported(above)) return Optional.of(above);
        return around(start).filter(this::fits)
                .min(Comparator.comparing((Block block) -> !isSupported(block))
                        .thenComparingDouble(block -> block.getLocation().distanceSquared(start.getLocation())));
    }

    /** @return the block on the ground below the place of death, or the surface of the water or lava. */
    private static Block surface(Location death) {
        final World world = death.getWorld();
        final int y = Math.clamp(death.getBlockY(), world.getMinHeight(), world.getMaxHeight() - 2);
        final Block start = world.getBlockAt(death.getBlockX(), y, death.getBlockZ());
        Block block = start;
        while (isSource(block) && isSource(block.getRelative(BlockFace.UP))) {
            block = block.getRelative(BlockFace.UP);
        }
        while (!isSupported(block)) {
            if (block.getY() == world.getMinHeight()) return start;
            block = block.getRelative(BlockFace.DOWN);
        }
        return block;
    }

    private static Stream<Block> around(Block middle) {
        final Stream.Builder<Block> result = Stream.builder();
        for (int x = -SEARCH_RADIUS; x <= SEARCH_RADIUS; x++) {
            for (int y = -SEARCH_RADIUS; y <= SEARCH_RADIUS; y++) {
                for (int z = -SEARCH_RADIUS; z <= SEARCH_RADIUS; z++) {
                    result.add(middle.getRelative(x, y, z));
                }
            }
        }
        return result.build();
    }

    /** Only replaces things like air, water and grass, so no part of a building or a Control Point. */
    private boolean fits(Block fence) {
        final World world = fence.getWorld();
        if (fence.getY() < world.getMinHeight() || fence.getY() + 1 >= world.getMaxHeight()) return false;
        final Block head = fence.getRelative(BlockFace.UP);
        return fence.isReplaceable() && head.isReplaceable() && !isWashedAway(head) && !game.controlPoints().isBeam(fence);
    }

    /** Water and lava that flow into a head break it. */
    private static boolean isWashedAway(Block head) {
        return head.isLiquid() || List.of(BlockFace.UP, BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST).stream()
                .anyMatch(face -> head.getRelative(face).isLiquid());
    }

    /** A fence may stand on the ground, or in water or lava. */
    private static boolean isSupported(Block block) {
        return isSource(block) || !block.getRelative(BlockFace.DOWN).isReplaceable();
    }

    /** @return whether this is water or lava that does not flow. */
    private static boolean isSource(Block block) {
        return block.isLiquid() && block.getBlockData() instanceof Levelled data && data.getLevel() == 0;
    }

    private static ItemStack itemOf(PlayerProfile profile) {
        final ItemStack head = ItemStack.of(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> meta.setPlayerProfile(profile));
        return head;
    }
}
