package uhc.plugin;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.RenderType;
import org.bukkit.scoreboard.Scoreboard;
import uhc.core.rules.ControlPoints;
import uhc.core.rules.GameConfig;
import uhc.core.rules.Team;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/** The teams and scores. They are normal Minecraft scoreboards, so they are saved with the world. */
public final class Scores {

    /** The scores that the sidebar shows during the match, each for ten seconds. */
    private static final List<String> SIDEBAR = List.of("RealTime", "Apples", "Mining", "Kills", "CpScore");
    private static final int SECONDS_PER_SCORE = 10;

    private final Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();

    /** Makes the teams and scores that do not exist yet. */
    public void create() {
        for (Team team : Team.values()) {
            handle(team).color(TeamStyle.of(team).text());
        }
        create("Hearts", Criteria.HEALTH, "Hearts", RenderType.HEARTS).setDisplaySlot(DisplaySlot.BELOW_NAME);
        create("HeartsList", Criteria.HEALTH, "Hearts", RenderType.HEARTS).setDisplaySlot(DisplaySlot.PLAYER_LIST);
        create("RealTime", Criteria.DUMMY, "Elapsed Time", RenderType.INTEGER);
        create("Apples", () -> Criteria.statistic(Statistic.USE_ITEM, Material.GOLDEN_APPLE), "Golden Apple", RenderType.INTEGER);
        create("Mining", Criteria.DUMMY, "I like mining-leaderboard", RenderType.INTEGER);
        create("Kills", Criteria.PLAYER_KILL_COUNT, "Kills", RenderType.INTEGER);
        create("CpScore", Criteria.DUMMY, "Control Point score", RenderType.INTEGER);
        create("Rank", Criteria.DUMMY, "Rank", RenderType.INTEGER);
        create("DamageTaken", () -> Criteria.statistic(Statistic.DAMAGE_TAKEN), "DamageTaken", RenderType.INTEGER);
    }

    private Objective create(String name, Criteria criteria, String title, RenderType type) {
        return create(name, () -> criteria, title, type);
    }

    /** @param criteria is only used for a new score. The simulated server in the tests does not have statistics. */
    private Objective create(String name, Supplier<Criteria> criteria, String title, RenderType type) {
        final Objective existing = board.getObjective(name);
        return existing != null ? existing : board.registerNewObjective(name, criteria.get(), Component.text(title), type);
    }

    /** Empties all teams and scores, and shows the ranks. */
    public void reset(Community community, GameConfig config) {
        create();
        for (Team team : Team.values()) {
            clear(team);
        }
        for (String name : List.of("RealTime", "Apples", "Mining", "Kills", "CpScore", "Rank", "DamageTaken")) {
            final Objective objective = objective(name);
            for (String entry : List.copyOf(board.getEntries())) {
                if (objective.getScore(entry).isScoreSet()) objective.getScore(entry).resetScore();
            }
        }
        community.participants().forEach(player -> set("Rank", player.name(), player.rank()));
        set("RealTime", "NightTime", 600);
        set("RealTime", "CarePackages", config.carePackages());
        set("RealTime", "ControlPoints", config.controlPoint());
        set("RealTime", "TraitorFaction", config.traitors());
        for (int i = 0; i < config.perkScores().size(); i++) {
            set("CpScore", "Perk" + (i + 1), config.perkScores().get(i));
        }
        set("CpScore", "TimeVictory", config.winningScore());
        objective("Rank").setDisplaySlot(DisplaySlot.SIDEBAR);
    }

    /** Updates the sidebar. Call this every second. */
    public void update(int seconds, ControlPoints points) {
        set("RealTime", "CurrentTime", seconds);
        for (Team team : Team.values()) {
            if (points.total(team) > 0) {
                set("CpScore", team.title(), points.total(team));
                objective("CpScore").getScore(team.title()).customName(Component.text(team.title(), TeamStyle.of(team).text()));
            }
        }
        if (seconds % SECONDS_PER_SCORE == 0) {
            objective(SIDEBAR.get(seconds / SECONDS_PER_SCORE % SIDEBAR.size())).setDisplaySlot(DisplaySlot.SIDEBAR);
        }
    }

    public int get(String objective, String entry) {
        return objective(objective).getScore(entry).getScore();
    }

    public void set(String objective, String entry, int value) {
        objective(objective).getScore(entry).setScore(value);
    }

    public void add(String objective, String entry, int value) {
        set(objective, entry, get(objective, entry) + value);
    }

    public void setForEverybody(String objective, int value) {
        Bukkit.getOnlinePlayers().forEach(player -> set(objective, player.getName(), value));
    }

    // ---- Teams ----

    /** @return the team of a player, or {@code null}. */
    public Team teamOf(String player) {
        final org.bukkit.scoreboard.Team team = board.getEntryTeam(player);
        if (team == null) return null;
        for (Team candidate : Team.values()) {
            if (team.getName().equals(id(candidate))) return candidate;
        }
        return null;
    }

    public Team teamOf(Player player) {
        return teamOf(player.getName());
    }

    /** Replaces all teams. */
    public void assign(List<? extends Collection<String>> teams) {
        if (teams.size() > Team.values().length) {
            throw new IllegalArgumentException("There are " + teams.size() + " teams, but only " + Team.values().length + " colors.");
        }
        for (Team team : Team.values()) {
            clear(team);
            if (team.ordinal() < teams.size()) {
                teams.get(team.ordinal()).forEach(handle(team)::addEntry);
            }
        }
    }

    public Collection<String> members(Team team) {
        return handle(team).getEntries();
    }

    private void clear(Team team) {
        List.copyOf(handle(team).getEntries()).forEach(handle(team)::removeEntry);
    }

    private org.bukkit.scoreboard.Team handle(Team team) {
        final org.bukkit.scoreboard.Team existing = board.getTeam(id(team));
        return existing != null ? existing : board.registerNewTeam(id(team));
    }

    private static String id(Team team) {
        return "Team" + team.ordinal();
    }

    private Objective objective(String name) {
        final Objective objective = board.getObjective(name);
        if (objective == null) throw new IllegalStateException("The score " + name + " does not exist.");
        return objective;
    }
}
