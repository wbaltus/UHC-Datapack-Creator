package uhc.plugin;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import uhc.core.data.LogEvent;
import uhc.core.rules.Match;
import uhc.core.rules.Match.Phase;
import uhc.core.rules.Team;
import uhc.core.rules.VictoryRules.Winner;
import uhc.plugin.Game.Survivor;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Writes what happens in a match to the server log, so that the tools can make the results of the season. Players do not see these
 * lines, but the person at the console does. The traitors are therefore only written when the match is decided.
 */
public final class MatchLog {

    /**
     * Why a player died.
     *
     * @param killer the player who gets the kill, or {@code null}.
     * @param source the type of the entity or damage, such as {@code player}, {@code wolf} or {@code lava}.
     */
    public record Cause(String killer, String source) {

        public static Cause of(PlayerDeathEvent event) {
            final Player victim = event.getEntity();
            final Player killer = victim.getKiller();
            Entity source = event.getDamageSource().getCausingEntity();
            if (source == null || source == victim) {
                source = event.getDamageSource().getDirectEntity();
            }
            return new Cause(killer == null || killer == victim ? null : killer.getName(), source == null || source == victim
                    ? event.getDamageSource().getDamageType().getKey().getKey()
                    : source.getType().getKey().getKey());
        }
    }

    private final Game game;

    MatchLog(Game game) {
        this.game = game;
    }

    /** Matches on a server in offline mode are tests with bots. */
    public void started() {
        write("start", "date", LocalDate.now().toString(), "test", String.valueOf(!Bukkit.getOnlineMode()));
        Bukkit.getOnlinePlayers().forEach(this::joined);
    }

    /** Registers a player on a team, at the start or when they join later. */
    public void joined(Player player) {
        final Team team = game.scores().teamOf(player);
        if (team != null && game.isStarted()) write("join", "player", player.getName(), "team", key(team));
    }

    public void left(Player player) {
        write("leave", "player", player.getName());
    }

    /** A living player did not come back in time. The line is written later, but has the time at which they left. */
    public void retired(String name, long left) {
        write("retirement", "time", String.valueOf(left / Match.TICKS_PER_SECOND), "player", name);
    }

    /** @param comesBack whether the player respawns. Such a death does not count for the results. */
    public void died(Player player, Cause cause, boolean comesBack) {
        write("death", "player", player.getName(), "killer", cause.killer() == null ? "" : cause.killer(),
                "cause", cause.source(), "final", String.valueOf(!comesBack));
    }

    public void ironMan(String name) {
        write("iron_man", "player", name);
    }

    public void won(Winner winner, boolean captured) {
        traitors();
        write("victory", "type", captured ? "control_point" : "last_alive",
                "winner", winner.isTraitors() ? "traitors" : key(winner.team()),
                "alive", String.join(",", game.survivors().stream().map(Survivor::name).toList()));
    }

    public void stopped() {
        if (!game.isStarted()) return;
        if (game.state().match.phase() == Phase.RUNNING) traitors();
        write("stop");
    }

    private void traitors() {
        write("traitors", "players", String.join(",", List.copyOf(game.state().traitors.values())));
    }

    private static String key(Team team) {
        return team.name().toLowerCase(Locale.ROOT);
    }

    /** @param values names, each followed by its value. They can replace the time. */
    private void write(String event, String... values) {
        final Map<String, String> all = new LinkedHashMap<>();
        all.put("season", game.community().settings().season().replace(' ', '_'));
        all.put("time", String.valueOf(game.state().match.seconds()));
        for (int i = 0; i < values.length; i += 2) {
            all.put(values[i], values[i + 1]);
        }
        game.plugin().getLogger().info(new LogEvent(event, all).format());
    }
}
