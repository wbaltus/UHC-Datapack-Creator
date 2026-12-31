package uhc.functions;

import uhc.core.Datapack;
import uhc.core.Namespace;

/**
 * A part of the datapack that can be added to a namespace.
 */
public interface DatapackFunction {

    /**
     * Adds the files of this part to the datapack.
     *
     * @param datapack  the complete datapack, for files that belong in another namespace.
     * @param namespace the namespace of this program.
     */
    void register(Datapack datapack, Namespace namespace);
}
