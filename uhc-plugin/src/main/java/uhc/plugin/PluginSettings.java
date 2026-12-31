package uhc.plugin;

import org.bukkit.configuration.ConfigurationSection;
import uhc.core.rules.GameConfig;
import uhc.core.rules.TraitorMode;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * The options in {@code config.yml}.
 *
 * @param offlineTime how long somebody without a connection counts as alive, in seconds.
 */
public record PluginSettings(Path communityFolder, GameConfig game, int offlineTime) {

    /** Replaces the folder in the configuration, which is useful during development. */
    private static final String FOLDER_PROPERTY = "uhc.data";

    public static PluginSettings read(ConfigurationSection config) {
        final GameConfig normal = GameConfig.standard();
        final List<Integer> perks = config.getIntegerList("control-points.perks");
        final GameConfig game = new GameConfig(
                config.getInt("times.pvp-message", normal.pvpMessage()),
                config.getInt("times.eternal-day", normal.eternalDay()),
                config.getInt("times.respawn", normal.respawnTime()),
                config.getBoolean("respawn-before-kills", normal.respawnBeforeKills()),
                config.getInt("times.care-packages", normal.carePackages()),
                config.getInt("times.control-point", normal.controlPoint()),
                config.getInt("times.traitors", normal.traitors()),
                config.getInt("times.quotes", normal.quoteInterval()),
                config.getInt("times.death-match", normal.deathMatchDelay()),
                config.getInt("times.predictions", normal.predictionInterval()),
                normal.ironManDamage(), normal.controlPointRates(),
                config.getInt("control-points.second-opens-at", normal.secondPointScore()),
                config.getInt("control-points.win-at", normal.winningScore()),
                perks.isEmpty() ? normal.perkScores() : perks,
                TraitorMode.valueOf(config.getString("traitor-mode", normal.traitorMode().name()).toUpperCase(Locale.ROOT)));
        final String folder = System.getProperty(FOLDER_PROPERTY, config.getString("community-folder", "plugins/UHC/community"));
        return new PluginSettings(Path.of(folder), game, config.getInt("times.offline", 300));
    }
}
