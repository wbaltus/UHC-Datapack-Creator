package uhc.core;

/**
 * The names and version numbers of the datapack.
 */
public final class DatapackConfig {

    private DatapackConfig() {
    }

    /** The version of this program. */
    public static final String VERSION = "4.0";

    /** The Minecraft version for which the datapack is made. */
    public static final String MINECRAFT_VERSION = "1.21.11";

    /** The data pack format of {@link #MINECRAFT_VERSION}. */
    public static final int PACK_FORMAT_MAJOR = 94;
    public static final int PACK_FORMAT_MINOR = 1;

    public static final String PACK_DESCRIPTION = "A datapack designed specifically for UHC. Version: " + VERSION + ".";

    public static final String MINECRAFT_NAMESPACE = "minecraft";

    /** The namespace of everything that is made by this program, for example {@code uhc:startup/start_game}. */
    public static final String CUSTOM_NAMESPACE = "uhc";

    /** @return the name of the folder of the datapack of a season. */
    public static String getFolderName(String uhcNumber) {
        return "uhc-datapack-" + uhcNumber + "v" + VERSION;
    }
}
