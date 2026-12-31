package uhc.components.loot_tables;

import uhc.resource.attribute.AttributeId;
import uhc.resource.effect.EffectId;
import uhc.resource.enchantment.EnchantmentId;
import uhc.resource.entity.EntityId;
import uhc.resource.item.ItemResource;
import uhc.util.ColorUtil;
import uhc.util.Json;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static uhc.core.Constants.TICK_TO_SECOND;

/**
 * An item in a loot table. A higher weight gives a higher chance to get the item.
 */
public class LootEntry {

    private final int weight;
    private final String item;
    private final Map<String, Object> components = new LinkedHashMap<>();
    private Map<String, Object> count;
    private String name;

    private LootEntry(int weight, String item) {
        if (weight < 1) {
            throw new IllegalArgumentException("Loot Table Error: The weight of " + item + " must be at least 1.");
        }
        this.weight = weight;
        this.item = item;
    }

    public static LootEntry of(int weight, ItemResource item) {
        Objects.requireNonNull(item, "Loot Table Error: The item cannot be null.");
        return new LootEntry(weight, item.getResourceLocation());
    }

    /** Sets the number of items. */
    public LootEntry count(int count) {
        this.count = new LinkedHashMap<>();
        this.count.put("function", "minecraft:set_count");
        this.count.put("count", count);
        return this;
    }

    /** Sets the number of items with the given chance, otherwise it is a single item. */
    public LootEntry count(int count, double chance) {
        count(count);
        this.count.put("conditions", List.of(ordered("condition", "minecraft:random_chance", "chance", chance)));
        return this;
    }

    /** Sets the name of the item. */
    public LootEntry name(String name) {
        this.name = name;
        return this;
    }

    public LootEntry enchantment(EnchantmentId enchantment, int level) {
        return component("enchantments", Map.of(enchantment.getResourceLocation(), level));
    }

    public LootEntry maxStackSize(int size) {
        return component("max_stack_size", size);
    }

    /** Makes a spawn egg spawn a tamed horse. */
    public LootEntry horse(String horseName, float health, int variant, double jumpStrength, double speed) {
        return component("entity_data", ordered(
                "id", EntityId.HORSE.getResourceLocation(),
                "Health", health + "f",
                "Tame", 1,
                "Variant", variant,
                "CustomName", horseName,
                "attributes", List.of(
                        ordered("id", AttributeId.JUMP_STRENGTH.getResourceLocation(), "base", jumpStrength),
                        ordered("id", AttributeId.MOVEMENT_SPEED.getResourceLocation(), "base", speed))));
    }

    /** Gives a potion an effect. */
    public LootEntry potion(EffectId effect, int amplifier, int seconds, String hexColor, boolean ambient, boolean particles) {
        return component("potion_contents", ordered(
                "custom_color", ColorUtil.hexToInt(hexColor),
                "custom_effects", List.of(ordered(
                        "id", effect.getResourceLocation(),
                        "amplifier", amplifier,
                        "duration", seconds * TICK_TO_SECOND,
                        "ambient", ambient,
                        "show_particles", particles,
                        "show_icon", true))));
    }

    /** Fills a written book. Texts between asterisks, like {@code *this*}, are written in italics. */
    public LootEntry book(String title, String author, String... pages) {
        return component("written_book_content", ordered(
                "title", title,
                "author", author,
                "pages", Arrays.stream(pages).map(LootEntry::page).toList()));
    }

    int getWeight() { return weight; }

    String getItem() { return item; }

    Map<String, Object> build() {
        final List<Object> functions = new ArrayList<>();
        if (!components.isEmpty()) {
            functions.add(ordered("function", "minecraft:set_components", "components", components));
        }
        if (name != null) {
            functions.add(ordered("function", "minecraft:set_name", "name", List.of(Map.of("text", name))));
        }
        if (count != null) {
            functions.add(count);
        }

        final Map<String, Object> entry = ordered("type", "minecraft:item", "weight", weight, "name", item);
        if (!functions.isEmpty()) {
            entry.put("functions", functions);
        }
        return entry;
    }

    private LootEntry component(String id, Object value) {
        components.put(id, value);
        return this;
    }

    private static Object page(String content) {
        final List<Object> texts = new ArrayList<>();
        final String[] parts = content.split("\\*");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) continue;
            final boolean italic = i % 2 == 1;
            texts.add(italic ? ordered("text", parts[i], "italic", true) : ordered("text", parts[i]));
        }
        return Json.compact(texts.size() == 1 ? texts.get(0) : texts);
    }

    private static Map<String, Object> ordered(Object... keysAndValues) {
        final Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }
}
