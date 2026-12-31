package uhc.components.recipes;

import uhc.core.DatapackComponent;
import uhc.resource.item.ItemResource;
import uhc.resource.recipe.RecipeId;
import uhc.util.Json;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A recipe for the crafting table in which the positions of the ingredients matter.
 */
public class ShapedRecipe implements DatapackComponent {

    private final RecipeId id;
    private final List<String> pattern;
    private final Map<String, String> keys = new LinkedHashMap<>();
    private final ItemResource result;
    private final int count;

    /**
     * @param id     the name of the recipe.
     * @param result the item that is crafted.
     * @param count  the number of items that is crafted.
     * @param rows   the three rows of the crafting table, for example {@code " 1 "}.
     */
    public ShapedRecipe(RecipeId id, ItemResource result, int count, String... rows) {
        this.id = Objects.requireNonNull(id, "Recipe Error: RecipeId cannot be null.");
        this.result = Objects.requireNonNull(result, "Recipe Error: The result cannot be null.");
        this.count = count;
        this.pattern = List.of(rows);
    }

    /** Sets the item that belongs to a character of the pattern. */
    public ShapedRecipe key(char character, ItemResource item) {
        this.keys.put(String.valueOf(character), item.getResourceLocation());
        return this;
    }

    @Override public String getCategory() { return "recipe"; }

    @Override public String getPath() { return id.getPath() + ".json"; }

    @Override
    public String generateContent() {
        final Map<String, Object> resultItem = new LinkedHashMap<>();
        resultItem.put("id", result.getResourceLocation());
        resultItem.put("count", count);

        final Map<String, Object> recipe = new LinkedHashMap<>();
        recipe.put("type", "minecraft:crafting_shaped");
        recipe.put("category", "equipment");
        recipe.put("pattern", pattern);
        recipe.put("key", keys);
        recipe.put("result", resultItem);
        return Json.pretty(recipe);
    }
}
