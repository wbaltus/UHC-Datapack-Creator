package uhc.plugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;

/** The potions that an admin throws to go through the start of the game. Each is the same as a command. */
public enum StartPotion {
    SETUP("setup", "Developer Mode", "Set operational mode to Developer Mode.", 0x808080),
    TEAMS("teams", "Assign Teams", "Assign players to teams.", 0xFF9933),
    PREDICTIONS("predictions", "Predictions", "Who will win this season?", 0x6633CC),
    CALLS("calls", "Into Calls", "Allow players to gather in their Discord channel.", 0x3399FF),
    SPREAD("spread", "Spread players", "Spread players across the map.", 0x00CC66),
    SURVIVAL("survival", "Survival Mode", "Set operational mode to Ready to Play.", 0xCC3333),
    START("start", "Start Game", "Start the game. Good luck!", 0x00FF7F);

    private static final String KEY = "start_potion";

    private final String command;
    private final String title;
    private final String description;
    private final Color color;

    StartPotion(String command, String title, String description, int color) {
        this.command = command;
        this.title = title;
        this.description = description;
        this.color = Color.fromRGB(color);
    }

    /** @return the part after {@code /uhc}. */
    public String command() {
        return command;
    }

    /** Replaces the inventory of an admin by the potions. */
    public static void giveAll(Player admin, Game game) {
        admin.getInventory().clear();
        for (StartPotion potion : values()) {
            admin.getInventory().setItem(potion.ordinal(), potion.item(game));
        }
    }

    public ItemStack item(Game game) {
        final ItemStack item = ItemStack.of(Material.SPLASH_POTION);
        item.editMeta(PotionMeta.class, meta -> {
            meta.setColor(color);
            meta.displayName(Component.text(title).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(Component.text(description)));
            meta.getPersistentDataContainer().set(game.key(KEY), PersistentDataType.STRING, name());
        });
        return item;
    }

    public static Optional<StartPotion> of(ItemStack item, Game game) {
        final String name = item.getPersistentDataContainer().get(game.key(KEY), PersistentDataType.STRING);
        return Optional.ofNullable(name).map(StartPotion::valueOf);
    }
}
