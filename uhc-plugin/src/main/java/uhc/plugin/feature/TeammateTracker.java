package uhc.plugin.feature;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import uhc.core.rules.Team;
import uhc.plugin.Game;
import uhc.plugin.TeamStyle;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** The bundle that points to teammates when a player holds it. */
public final class TeammateTracker {

    private static final String KEY = "locate_teammate";

    private final Game game;

    public TeammateTracker(Game game) {
        this.game = game;
    }

    public void giveBundle(Player player) {
        final Team team = game.scores().teamOf(player);
        if (team == null) return;
        final ItemStack bundle = ItemStack.of(TeamStyle.of(team).bundle());
        bundle.addUnsafeEnchantment(Enchantment.VANISHING_CURSE, 1);
        bundle.editPersistentDataContainer(data -> data.set(game.key(KEY), PersistentDataType.BOOLEAN, true));
        player.getInventory().addItem(bundle);
    }

    /** Shows the direction of a random teammate in the same world, to everybody who holds a bundle of their own team. */
    public void tick() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            final ItemStack held = player.getInventory().getItemInMainHand();
            if (held.isEmpty() || !held.getPersistentDataContainer().has(game.key(KEY))) continue;
            final Team team = game.scores().teamOf(player);
            if (team == null || held.getType() != TeamStyle.of(team).bundle()) continue;

            final List<Player> teammates = new ArrayList<>();
            for (Player other : player.getWorld().getPlayers()) {
                if (other != player && other.getGameMode() != GameMode.SPECTATOR && game.scores().teamOf(other) == team) teammates.add(other);
            }
            if (teammates.isEmpty()) continue;
            final Player teammate = teammates.get(ThreadLocalRandom.current().nextInt(teammates.size()));
            final Vector direction = teammate.getEyeLocation().subtract(player.getLocation()).toVector();
            if (direction.lengthSquared() < 0.01) continue;
            show(player, direction.normalize(), team);
        }
    }

    private static void show(Player player, Vector direction, Team team) {
        final Particle.DustOptions dust = new Particle.DustOptions(TeamStyle.of(team).particle(), 1);
        for (int distance = 1; distance <= 3; distance++) {
            final Location place = player.getLocation().add(0, 1, 0).add(direction.clone().multiply(distance));
            player.spawnParticle(Particle.DUST, place, 1, 0, 0, 0, 0, dust);
        }
    }
}
