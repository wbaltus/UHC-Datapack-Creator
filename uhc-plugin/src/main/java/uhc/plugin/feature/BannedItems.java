package uhc.plugin.feature;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.Optional;

/** Replaces items that are not allowed as soon as a player holds them. */
public final class BannedItems {

    /** What a player gets instead, and the reason. */
    record Replacement(ItemStack item, String reason) {}

    public void check(Player player) {
        replacementFor(player.getInventory().getItemInMainHand()).ifPresent(replacement -> {
            player.getInventory().setItemInMainHand(replacement.item());
            player.sendMessage(Component.text(replacement.reason() + " NOT ALLOWED, YOU NAUGHTY BUM!", NamedTextColor.RED, TextDecoration.BOLD));
        });
    }

    static Optional<Replacement> replacementFor(ItemStack item) {
        return Optional.ofNullable(switch (item.getType()) {
            case POTION, SPLASH_POTION -> potion(item);
            case CROSSBOW -> item.containsEnchantment(Enchantment.PIERCING) ? new Replacement(ItemStack.of(Material.CROSSBOW), "PIERCING IS") : null;
            case BOW -> item.containsEnchantment(Enchantment.POWER) ? new Replacement(ItemStack.of(Material.BOW), "POWER IS") : null;
            case WOLF_ARMOR -> new Replacement(ItemStack.of(Material.LEATHER_HORSE_ARMOR), "WOLF ARMOR IS");
            case SUSPICIOUS_STEW -> new Replacement(ItemStack.of(Material.BOWL), "SUSPICIOUS STEW IS");
            default -> null;
        });
    }

    private static Replacement potion(ItemStack item) {
        final PotionType type = item.getItemMeta() instanceof PotionMeta meta ? meta.getBasePotionType() : null;
        if (type == PotionType.REGENERATION || type == PotionType.STRONG_REGENERATION || type == PotionType.LONG_REGENERATION) {
            return new Replacement(ItemStack.of(Material.GLASS_BOTTLE), "REGENERATION POTIONS ARE");
        }
        if (type == PotionType.STRONG_STRENGTH) {
            final ItemStack weaker = ItemStack.of(item.getType());
            weaker.editMeta(PotionMeta.class, meta -> meta.setBasePotionType(PotionType.STRENGTH));
            return new Replacement(weaker, "STRENGTH II POTIONS ARE");
        }
        return null;
    }
}
