package uhc.plugin.feature;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffectType;
import uhc.core.rules.WorldSize;
import uhc.plugin.Game;

/** Commands that are not part of a season. */
public final class Fun {

    private static final String IMPALER = "minecraft:trident[custom_name={\"text\":\"\",\"extra\":["
            + "{\"text\":\"aA\",\"color\":\"white\",\"obfuscated\":true},{\"text\":\"The\",\"color\":\"#8C3CC1\",\"bold\":true},"
            + "{\"text\":\" Impaler \",\"color\":\"#E280FF\",\"bold\":true},{\"text\":\"Aa\",\"color\":\"white\",\"obfuscated\":true}]},"
            + "lore=[\"This holy weapon impales anything it touches\"],damage=0,"
            + "enchantments={\"impaling\":255,\"fire_aspect\":255,\"sharpness\":255,\"efficiency\":255,\"loyalty\":255},"
            + "attribute_modifiers=[{id:\"armor\",type:\"armor\",amount:1000.0,operation:\"add_value\",slot:\"armor\",display:{type:\"hidden\"}},"
            + "{id:\"attack_damage\",type:\"attack_damage\",amount:1000.0,operation:\"add_value\",slot:\"mainhand\",display:{type:\"hidden\"}}],"
            + "unbreakable={}]";

    private final Game game;

    public Fun(Game game) {
        this.game = game;
    }

    /** Spreads everybody who stands near the center, at a height of 151. */
    public void battleRoyale() {
        final Location middle = new Location(game.overworld(), 0, 151, 0);
        for (Player player : game.overworld().getPlayers()) {
            if (player.getGameMode() != GameMode.CREATIVE && player.getLocation().distance(middle) <= 20) player.setGameMode(GameMode.SURVIVAL);
        }
        final WorldSize size = game.community().worldSize();
        game.command("execute in minecraft:overworld positioned 0 151 0 run spreadplayers 0 0 " + size.spreadDistance() + " "
                + size.startRange() + " true @a[distance=..20,gamemode=survival]");
    }

    public void godMode(Player player) {
        Startup.effect(player, PotionEffectType.RESISTANCE, 99999, 4, false);
        player.getInventory().setItemInMainHand(Bukkit.getItemFactory().createItemStack(IMPALER));
    }

    public void equipGear() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            final PlayerInventory inventory = player.getInventory();
            inventory.setHelmet(ItemStack.of(Material.IRON_HELMET));
            inventory.setChestplate(ItemStack.of(Material.IRON_CHESTPLATE));
            inventory.setLeggings(ItemStack.of(Material.IRON_LEGGINGS));
            inventory.setBoots(ItemStack.of(Material.IRON_BOOTS));
            inventory.setItemInOffHand(ItemStack.of(Material.SHIELD));
            inventory.setItemInMainHand(ItemStack.of(Material.IRON_AXE));
            inventory.setItem(9, ItemStack.of(Material.IRON_SWORD));
            Startup.effect(player, PotionEffectType.REGENERATION, 1, 255, false);
        }
    }
}
