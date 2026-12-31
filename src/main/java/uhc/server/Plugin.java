package uhc.server;

import uhc.game.GameOptions;

import java.util.List;

/**
 * A Paper plugin from the {@code plugins} folder.
 *
 * @param active whether the plugin is installed on the server.
 * @param files  the plugin itself and everything it needs, relative to the {@code plugins} folder.
 */
public record Plugin(boolean active, List<String> files) {

    /** All plugins. Change the file names here after updating a plugin. */
    public static final List<Plugin> ALL = List.of(
            of(GameOptions.OTHER_VERSIONS, "ViaVersion-5.7.1.jar", "ViaBackwards-5.7.1.jar"),
            of(GameOptions.DEBUG, "spark-1.10.119-bukkit.jar"),
            of(GameOptions.DEBUG, "Chunky-Bukkit-1.4.28.jar"),
            of(GameOptions.PROXIMITY_CHAT, "voicechat-bukkit-2.6.11.jar", "voicechat"));

    private static Plugin of(boolean active, String... files) {
        return new Plugin(active, List.of(files));
    }
}
