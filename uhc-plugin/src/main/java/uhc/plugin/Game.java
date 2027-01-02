package uhc.plugin;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import uhc.core.rules.Match;
import uhc.core.rules.MatchEvent;
import uhc.core.rules.Team;
import uhc.core.rules.VictoryRules;
import uhc.core.rules.VictoryRules.Living;
import uhc.plugin.feature.BannedItems;
import uhc.plugin.feature.CarePackages;
import uhc.plugin.feature.ControlPointFeature;
import uhc.plugin.feature.Deaths;
import uhc.plugin.feature.Ending;
import uhc.plugin.feature.Animals;
import uhc.plugin.feature.PlayerHeads;
import uhc.plugin.feature.Startup;
import uhc.plugin.feature.TeammateTracker;
import uhc.plugin.feature.Traitors;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

/**
 * Runs the match: it moves the clock, and tells each feature when it is its turn.
 */
public final class Game {

    private static final int SECONDS_PER_SAVE = 10;
    private static final int SECONDS_PER_PLAYER_SAVE = 60;

    /** A living player, who may have lost the connection for a moment. */
    public record Survivor(UUID id, String name) {}

    private final Plugin plugin;
    private final Path stateFile;
    private final PluginSettings settings;
    private final Scores scores;
    private Community community;
    private GameState state;

    private final Startup startup = new Startup(this);
    private final Deaths deaths = new Deaths(this);
    private final PlayerHeads heads = new PlayerHeads(this);
    private final Ending ending = new Ending(this);
    private final ControlPointFeature controlPoints = new ControlPointFeature(this);
    private final CarePackages carePackages = new CarePackages(this);
    private final Traitors traitors = new Traitors(this);
    private final TeammateTracker tracker = new TeammateTracker(this);
    private final Animals animals = new Animals(this);
    private final BannedItems bannedItems = new BannedItems();
    private final MatchLog log = new MatchLog(this);

    public Game(Plugin plugin, PluginSettings settings, Community community, Scores scores, GameState state) {
        this.plugin = plugin;
        this.stateFile = plugin.getDataPath().resolve("match.json");
        this.settings = settings;
        this.community = community;
        this.scores = scores;
        this.state = state;
    }

    // ---- Clock ----

    /** Is called every tick. The clock waits while nobody is online, for example after a restart. */
    public void tick() {
        if (!isStarted() || Bukkit.getOnlinePlayers().isEmpty()) return;

        for (MatchEvent event : state.match.tick(settings.game())) {
            handle(event);
        }
        deaths.respawnPlayers();
        animals.freezeWaterBelowHorses();
        tracker.tick();
        if (state.match.ticks() % 5 == 0) {
            Bukkit.getOnlinePlayers().forEach(bannedItems::check);
        }
        if (state.match.ticks() % Match.TICKS_PER_SECOND == 0) {
            second();
        }
    }

    private void handle(MatchEvent event) {
        switch (event) {
            case PVP_MESSAGE -> startup.showPvpMessage();
            case ETERNAL_DAY -> startup.startEternalDay();
            case QUOTE -> showQuote();
            case CARE_PACKAGES -> carePackages.drop();
            case CONTROL_POINT -> controlPoints.open();
            case TRAITORS -> traitors.choose();
            case TWO_MINUTES_LEFT -> ending.showMinutesLeft(2);
            case ONE_MINUTE_LEFT -> ending.showMinutesLeft(1);
            case DEATH_MATCH -> ending.startDeathMatch();
        }
        save();
    }

    private void second() {
        final int seconds = state.match.seconds();
        deaths.retirePlayers();
        ending.checkIronMan();
        if (seconds >= settings.game().controlPoint()) {
            controlPoints.second();
        }
        ending.checkLastAlive();
        traitors.showFaction();
        scores.update(seconds, state.controlPoints);
        if (seconds % SECONDS_PER_SAVE == 0) {
            save();
        }
        if (seconds % SECONDS_PER_PLAYER_SAVE == 0) {
            Bukkit.savePlayers();
        }
    }

    private void showQuote() {
        final List<String> quotes = community.quotes();
        if (!quotes.isEmpty()) {
            Messages.everybody().sendMessage(Component.text(quotes.get(ThreadLocalRandom.current().nextInt(quotes.size()))));
        }
    }

    // ---- Players ----

    /** @return everybody who is alive, including players that come back soon and players that just lost the connection. */
    public List<Survivor> survivors() {
        final Map<UUID, Survivor> result = new LinkedHashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isAlive(player)) {
                result.put(player.getUniqueId(), new Survivor(player.getUniqueId(), player.getName()));
            }
        }
        state.offline.forEach((id, player) -> {
            if (!isAwayTooLong(player)) result.putIfAbsent(id, new Survivor(id, player.name()));
        });
        return List.copyOf(result.values());
    }

    /** @return whether the time to come back has run out. */
    public boolean isAwayTooLong(GameState.Offline player) {
        return player.since() < state.match.ticks() - (long) settings.offlineTime() * Match.TICKS_PER_SECOND;
    }

    /** @return the survivors, in the form that the rules need. */
    public List<Living> living() {
        final List<Living> result = new ArrayList<>();
        for (Survivor survivor : survivors()) {
            result.add(new Living(scores.teamOf(survivor.name()), state.traitors.containsKey(survivor.id())));
        }
        return result;
    }

    public boolean isAlive(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR || state.respawning.containsKey(player.getUniqueId());
    }

    /** @return the online players on a team that are playing right now. */
    public List<Player> activeMembers(Team team) {
        final List<Player> result = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() != GameMode.SPECTATOR && scores.teamOf(player) == team) result.add(player);
        }
        return result;
    }

    public void joined(Player player) {
        final boolean wasAlive = state.offline.remove(player.getUniqueId()) != null;
        if (isStarted() && wasAlive && player.getGameMode() == GameMode.SPECTATOR && isAliveInState(player)) {
            // The server crashed, and Minecraft restored an older game mode
            player.setGameMode(GameMode.SURVIVAL);
        }
        if (isStarted() && state.dead.contains(player.getUniqueId())) {
            player.setGameMode(GameMode.SPECTATOR);
            if (state.dropped.contains(player.getUniqueId())) player.getInventory().clear();
        }
        if (isStarted() && !state.dead.contains(player.getUniqueId())) {
            log.joined(player);
        }
        controlPoints.showBars(player);
    }

    private boolean isAliveInState(Player player) {
        return !state.dead.contains(player.getUniqueId()) && !state.respawning.containsKey(player.getUniqueId());
    }

    public void left(Player player) {
        if (rememberAway(player)) {
            log.left(player);
            save();
        }
    }

    /** @return whether the player is alive, so that their time to come back starts. */
    private boolean rememberAway(Player player) {
        if (!isStarted() || !isAlive(player) || state.dead.contains(player.getUniqueId())) return false;
        final long now = state.match.ticks();
        state.offline.put(player.getUniqueId(), new GameState.Offline(player.getName(), now, now, Belongings.of(player)));
        return true;
    }

    /** Saves the match when the server stops. Paper stops the plugin before the players leave. */
    public void close() {
        Bukkit.getOnlinePlayers().forEach(this::rememberAway);
        save();
    }

    // ---- State ----

    /** @param captured whether the winner captured the Control Point. Otherwise, they are the last ones alive. */
    public void win(VictoryRules.Winner winner, boolean captured) {
        final boolean isFirst = state.match.phase() == Match.Phase.RUNNING;
        ending.win(winner, captured);
        if (isFirst) {
            state.victoryAt = state.match.ticks();
            deaths.shortenCountdowns();
        }
        save();
    }

    /** Stops the match, and forgets everything about it. */
    public void reset() {
        log.stopped();
        controlPoints.close();
        heads.removeAll();
        state = new GameState();
        save();
    }

    public void save() {
        state.living.clear();
        state.teams.clear();
        for (Team team : Team.values()) {
            state.teams.add(List.copyOf(scores.members(team)));
        }
        if (isStarted()) {
            survivors().forEach(survivor -> state.living.put(survivor.id(), survivor.name()));
        }
        try {
            state.save(stateFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "The match cannot be saved. It cannot continue after a restart.", e);
        }
    }

    public boolean isStarted() {
        return state.match.isStarted();
    }

    public void setCommunity(Community community) {
        this.community = community;
    }

    /** Runs a Minecraft command from the console, for the few things that have no function in the API. */
    public void command(String command) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    public NamespacedKey key(String name) {
        return new NamespacedKey(plugin, name);
    }

    public World overworld() {
        return Bukkit.getWorlds().getFirst();
    }

    public Plugin plugin() {
        return plugin;
    }

    public PluginSettings settings() {
        return settings;
    }

    public Community community() {
        return community;
    }

    public Scores scores() {
        return scores;
    }

    public GameState state() {
        return state;
    }

    public MatchLog log() {
        return log;
    }

    public Startup startup() {
        return startup;
    }

    public Deaths deaths() {
        return deaths;
    }

    public PlayerHeads heads() {
        return heads;
    }

    public ControlPointFeature controlPoints() {
        return controlPoints;
    }

    public TeammateTracker tracker() {
        return tracker;
    }

    public Traitors traitors() {
        return traitors;
    }

    public Animals animals() {
        return animals;
    }
}
