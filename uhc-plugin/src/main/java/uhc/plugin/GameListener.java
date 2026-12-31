package uhc.plugin;

import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import uhc.core.rules.Match.Phase;

import java.util.EnumSet;
import java.util.Set;

/** Passes on what happens in Minecraft to the features. */
public final class GameListener implements Listener {

    /** The blocks on the mining leaderboard. */
    private static final Set<Material> MINING =
            EnumSet.of(Material.STONE, Material.DEEPSLATE, Material.DIORITE, Material.ANDESITE, Material.GRANITE);

    private final Game game;
    private final UhcCommand command;

    public GameListener(Game game, UhcCommand command) {
        this.game = game;
        this.command = command;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        game.joined(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        game.left(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        final Player player = event.getEntity();
        if (game.state().match.phase() == Phase.PREDICTIONS) {
            game.startup().predictLoser(player);
        } else if (game.isStarted() && player.getGameMode() != GameMode.SPECTATOR) {
            final boolean killed = player.getKiller() != null && player.getKiller() != player;
            final Location place = player.getLocation();
            Bukkit.getScheduler().runTask(game.plugin(), () -> game.deaths().died(player, killed, place));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (game.isStarted() && MINING.contains(event.getBlock().getType())) {
            game.scores().add("Mining", event.getPlayer().getName(), 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTame(EntityTameEvent event) {
        if (game.isStarted() && event.getEntity() instanceof Wolf wolf && event.getOwner() instanceof Player owner) {
            // Minecraft changes the wolf after this event
            Bukkit.getScheduler().runTask(game.plugin(), () -> game.animals().tamed(wolf, owner));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (game.isStarted() && event.getEntity() instanceof Wolf wolf && !wolf.isAdult()) {
            event.setCancelled(true);
            game.animals().replacePuppy(wolf);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onThrow(PlayerLaunchProjectileEvent event) {
        final Player player = event.getPlayer();
        if (player.getGameMode() != GameMode.CREATIVE || !player.hasPermission(UhcCommand.PERMISSION)) return;
        StartPotion.of(event.getItemStack(), game).ifPresent(potion -> {
            event.setShouldConsume(false);
            // Setup replaces the inventory, which is not possible while the potion is thrown
            Bukkit.getScheduler().runTask(game.plugin(), () -> command.run(player, potion.command()));
        });
    }
}
