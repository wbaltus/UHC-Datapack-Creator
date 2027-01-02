package uhc.plugin;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * What a player had when they left, and where. Minecraft cannot drop the items of somebody who is offline, so they are kept here until
 * the player returns or retires. It only has simple fields, so that it can be saved.
 *
 * @param skin for the head, or {@code null}.
 * @param items in the format of Minecraft, as text.
 */
public record Belongings(String world, double x, double y, double z, float yaw, String skin, String items) {

    public static Belongings of(Player player) {
        final Location place = player.getLocation();
        final String skin = player.getPlayerProfile().getProperties().stream().filter(property -> property.getName().equals("textures"))
                .map(ProfileProperty::getValue).findFirst().orElse(null);
        // Items with this curse also disappear at a death
        final List<ItemStack> items = Stream.of(player.getInventory().getContents())
                .filter(item -> item != null && !item.isEmpty() && !item.containsEnchantment(Enchantment.VANISHING_CURSE)).toList();
        return new Belongings(place.getWorld().getName(), place.getX(), place.getY(), place.getZ(), place.getYaw(), skin,
                items.isEmpty() ? "" : Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(items)));
    }

    /** @return the place where the player left, or {@code null} if that world does not exist anymore. */
    public Location location() {
        final World found = Bukkit.getWorld(world);
        return found == null ? null : new Location(found, x, y, z, yaw, 0);
    }

    public List<ItemStack> itemStacks() {
        return items.isEmpty() ? List.of() : List.of(ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(items)));
    }

    public PlayerProfile profile(UUID id, String name) {
        final PlayerProfile profile = Bukkit.createProfile(id, name);
        if (skin != null) profile.setProperty(new ProfileProperty("textures", skin));
        return profile;
    }
}
