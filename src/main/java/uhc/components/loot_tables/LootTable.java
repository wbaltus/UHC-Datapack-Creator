package uhc.components.loot_tables;

import uhc.core.DatapackComponent;
import uhc.resource.loot_table.LootTableId;
import uhc.util.Json;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * The items that can appear in a chest.
 *
 * @param id         the name of the loot table.
 * @param minRolls   the minimum number of items.
 * @param maxRolls   the maximum number of items.
 * @param bonusRolls the extra items per point of luck.
 * @param entries    the items to choose from.
 */
public record LootTable(LootTableId id, int minRolls, int maxRolls, int bonusRolls,
                        List<LootEntry> entries) implements DatapackComponent {

    public LootTable {
        Objects.requireNonNull(id, "Loot Table Error: LootTableId cannot be null.");
        entries = List.copyOf(entries);
    }

    @Override public String getCategory() { return "loot_table"; }

    @Override
    public String getPath() {
        final String location = id.getResourceLocation();
        return location.substring(location.indexOf(':') + 1) + ".json";
    }

    @Override
    public String generateContent() {
        final Map<String, Object> rolls = new LinkedHashMap<>();
        rolls.put("type", "minecraft:uniform");
        rolls.put("min", minRolls);
        rolls.put("max", maxRolls);

        final Map<String, Object> pool = new LinkedHashMap<>();
        pool.put("rolls", rolls);
        pool.put("bonus_rolls", bonusRolls);
        pool.put("entries", entries.stream().map(LootEntry::build).toList());

        final Map<String, Object> table = new LinkedHashMap<>();
        table.put("type", "minecraft:chest");
        table.put("pools", List.of(pool));
        return Json.pretty(table);
    }

    /** @return for every item the chance that a roll gives it. */
    public String describeRates() {
        final double total = entries.stream().mapToInt(LootEntry::getWeight).sum();
        final StringBuilder result = new StringBuilder("Total weight: " + total);
        for (int i = 0; i < entries.size(); i++) {
            final LootEntry entry = entries.get(i);
            result.append(String.format(Locale.ROOT, "%n#%d %s %.2f%%", i + 1, entry.getItem(), 100 * entry.getWeight() / total));
        }
        return result.toString();
    }
}
