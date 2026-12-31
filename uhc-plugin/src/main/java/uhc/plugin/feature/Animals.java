package uhc.plugin.feature;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Dolphin;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import uhc.core.rules.Team;
import uhc.plugin.Game;
import uhc.plugin.TeamStyle;

/** Changes to wolves and horses. */
public final class Animals {

    private final Game game;

    public Animals(Game game) {
        this.game = game;
    }

    /** Gives a wolf the color of the team of its owner, and the health of a player. */
    public void tamed(Wolf wolf, Player owner) {
        final Team team = game.scores().teamOf(owner);
        if (team != null) wolf.setCollarColor(TeamStyle.of(team).collar());
        final AttributeInstance health = wolf.getAttribute(Attribute.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(20);
            wolf.setHealth(Math.min(wolf.getHealth(), 20));
        }
    }

    /** Replaces a puppy, so that nobody can breed an army of wolves. */
    public void replacePuppy(Wolf puppy) {
        puppy.getWorld().spawn(puppy.getLocation(), Dolphin.class);
    }

    /** Lets horses walk on water. */
    public void freezeWaterBelowHorses() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!(player.getVehicle() instanceof Horse)) continue;
            final Block middle = player.getLocation().getBlock();
            for (int x = -2; x <= 2; x++) {
                for (int y = -2; y <= 0; y++) {
                    for (int z = -2; z <= 2; z++) {
                        final Block block = middle.getRelative(x, y, z);
                        if (block.getType() == Material.WATER) block.setType(Material.ICE);
                    }
                }
            }
        }
    }
}
