package uhc.plugin;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import uhc.core.data.CommunityFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;

/**
 * The entry point of the plugin. It is not final, because the simulated server in the tests extends it.
 */
public class UhcPlugin extends JavaPlugin {

    private Game game;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        final PluginSettings settings;
        final Community community;
        try {
            settings = PluginSettings.read(getConfig());
            community = Community.read(new CommunityFiles(settings.communityFolder()));
        } catch (IOException | IllegalArgumentException e) {
            getLogger().severe("The plugin cannot start. " + e.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        final Scores scores = new Scores();
        scores.create();
        final Path file = getDataPath().resolve("match.json");
        final boolean known = Files.exists(file);
        game = new Game(this, settings, community, scores, loadState(file));
        if (!known) {
            game.startup().prepareWorld();
        }
        if (game.isStarted()) {
            scores.assign(game.state().teams);
            getLogger().info("The match continues at " + game.state().match.seconds() + " seconds, when the first player joins.");
        }

        final UhcCommand command = new UhcCommand(game);
        registerCommand("uhc", "Runs a season of UltraHardCore.", command);
        Bukkit.getPluginManager().registerEvents(new GameListener(game, command), this);
        Bukkit.getScheduler().runTaskTimer(this, game::tick, 1, 1);
        Bukkit.getOnlinePlayers().forEach(game::joined);
    }

    /** Reads the match from before a restart. A damaged file is kept, so that it can be repaired. */
    private GameState loadState(Path file) {
        if (Files.notExists(file)) {
            return new GameState();
        }
        try {
            return GameState.load(file);
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "The saved match cannot be read. It is kept as match-damaged.json.", e);
            try {
                Files.move(file, file.resolveSibling("match-damaged.json"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveError) {
                getLogger().log(Level.SEVERE, "The saved match cannot be kept.", moveError);
            }
            return new GameState();
        }
    }

    @Override
    public void onDisable() {
        if (game != null) game.close();
    }

    public Game game() {
        return game;
    }
}
