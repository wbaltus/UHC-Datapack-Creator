package uhc.functions.init;

import uhc.components.functions.FunctionPath;
import uhc.components.tags.FunctionTag;
import uhc.components.tags.FunctionTagPath;
import uhc.core.Datapack;
import uhc.core.DatapackConfig;
import uhc.core.Namespace;
import uhc.functions.DatapackFunction;

/**
 * Tells Minecraft to run {@link LoadFunction} when the server loads the datapack.
 */
public class LoadTag implements DatapackFunction {

    @Override
    public void register(Datapack datapack, Namespace namespace) {
        final FunctionTag tag = new FunctionTag(FunctionTagPath.LOAD);
        tag.addFunction(FunctionPath.LOAD);
        datapack.getOrCreateNamespace(DatapackConfig.MINECRAFT_NAMESPACE).addComponent(tag);
    }
}
