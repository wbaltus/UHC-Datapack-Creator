package uhc.core;

import uhc.components.StaticFile;
import uhc.components.recipes.ShapedRecipe;
import uhc.functions.DatapackFunction;
import uhc.functions.FunctionModules;
import uhc.functions.care_packages.SupplyDrop;
import uhc.game.GameOptions;
import uhc.resource.block.BlockId;
import uhc.resource.block.ColorableBlock;
import uhc.resource.block.DynamicBlock;
import uhc.resource.color.DyeColor;
import uhc.resource.item.ItemId;
import uhc.resource.recipe.RecipeId;

import java.io.IOException;

/**
 * Puts all parts of the datapack together. The data files have to be loaded first.
 */
public final class DatapackFactory {

    private DatapackFactory() {}

    /** Folders in the project with files that are copied to the datapack. */
    private static final String WORLD_GENERATION = "worldgen";
    private static final String TAGS = "tags";

    /** @return the complete datapack, which still has to be written to files. */
    public static Datapack create() throws IOException {
        final Datapack datapack = new Datapack();
        final Namespace namespace = datapack.getOrCreateNamespace(DatapackConfig.CUSTOM_NAMESPACE);

        for (DatapackFunction module : FunctionModules.getActive()) {
            module.register(datapack, namespace);
        }
        namespace.addComponent(createHeadRecipe());
        if (GameOptions.CARE_PACKAGES) {
            namespace.addComponent(SupplyDrop.create());
        }
        StaticFile.addFolder(namespace, TAGS);
        StaticFile.addFolder(datapack.getOrCreateNamespace(DatapackConfig.MINECRAFT_NAMESPACE), WORLD_GENERATION);
        return datapack;
    }

    /** Players can make a dragon head, which cannot be found in the world. */
    private static ShapedRecipe createHeadRecipe() {
        return new ShapedRecipe(RecipeId.DRAGON_HEAD, BlockId.DRAGON_HEAD, 1, "   ", "121", "   ")
                .key('1', ItemId.ENDER_EYE)
                .key('2', DynamicBlock.color(DyeColor.BLACK, ColorableBlock.WOOL));
    }
}
