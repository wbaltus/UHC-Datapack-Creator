package uhc.plugin.feature;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentBuilder;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.structure.Structure;
import org.bukkit.util.BoundingBox;
import uhc.core.data.Building;
import uhc.core.data.ControlPointLocation;
import uhc.core.rules.ControlPoints;
import uhc.core.rules.ControlPoints.Event;
import uhc.core.rules.Team;
import uhc.core.rules.VictoryRules;
import uhc.plugin.Game;
import uhc.plugin.Messages;
import uhc.plugin.TeamStyle;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/** Builds the control points, and shows and rewards what happens there. */
public final class ControlPointFeature {

    private static final int RADIUS = 6;
    private static final int TOP_OF_BEAM = 257;
    private static final int PERK_SECONDS = 999_999;
    private static final String WAYPOINT = "uhc_control_point_";

    private final Game game;
    private final List<BossBar> bars = List.of(newBar(), newBar());

    public ControlPointFeature(Game game) {
        this.game = game;
    }

    private static BossBar newBar() {
        return BossBar.bossBar(Component.empty(), 0, BossBar.Color.WHITE, BossBar.Overlay.PROGRESS);
    }

    // ---- Building ----

    /** Builds all possible control points, so that nobody knows which ones are used. */
    public void build(List<ControlPointLocation> locations) {
        for (ControlPointLocation location : locations) {
            final Block beacon = beacon(location);
            final World world = beacon.getWorld();
            final List<CompletableFuture<Chunk>> chunks = new ArrayList<>();
            for (int x = beacon.getX() - RADIUS >> 4; x <= beacon.getX() + RADIUS >> 4; x++) {
                for (int z = beacon.getZ() - RADIUS >> 4; z <= beacon.getZ() + RADIUS >> 4; z++) {
                    chunks.add(world.getChunkAtAsync(x, z));
                }
            }
            CompletableFuture.allOf(chunks.toArray(CompletableFuture[]::new)).thenRun(() -> build(location, beacon)).exceptionally(error -> {
                game.plugin().getLogger().log(Level.SEVERE, "The control point at " + location.location() + " cannot be built.", error);
                return null;
            });
        }
    }

    private void build(ControlPointLocation location, Block beacon) {
        final NamespacedKey key = new NamespacedKey("uhc", Building.forBiome(location.biome()).structure());
        final Structure structure = Objects.requireNonNull(Bukkit.getStructureManager().loadStructure(key), () -> key + " does not exist.");
        structure.place(beacon.getLocation().subtract(RADIUS, 2, RADIUS), false, StructureRotation.NONE, Mirror.NONE, 0, 1, new Random());
        protectBeam(beacon, 12);
        game.plugin().getLogger().info("Built a control point at " + location.location() + ".");
    }

    /** Replaces everything that stops the beam of the beacon. */
    private static void protectBeam(Block beacon, int from) {
        final Tag<Material> blocking = Objects.requireNonNull(
                Bukkit.getTag(Tag.REGISTRY_BLOCKS, new NamespacedKey("uhc", "block_beacon_light"), Material.class));
        for (int y = beacon.getY() + from; y <= TOP_OF_BEAM; y++) {
            final Block block = beacon.getWorld().getBlockAt(beacon.getX(), y, beacon.getZ());
            if (blocking.isTagged(block.getType())) block.setType(Material.GLASS);
        }
    }

    // ---- Opening ----

    public void open() {
        Messages.title("Control Point 1", "is now enabled!");
        removeLid(1);
        for (int number = 1; number <= 2; number++) {
            final Block beacon = beacon(number);
            final String tag = WAYPOINT + number;
            beacon.getChunk().setForceLoaded(true);
            beacon.getWorld().spawn(beacon.getLocation().add(0.5, 0, 0.5), ArmorStand.class, stand -> {
                stand.setInvulnerable(true);
                stand.setMarker(true);
                stand.setInvisible(true);
                stand.addScoreboardTag(tag);
                stand.registerAttribute(Attribute.WAYPOINT_TRANSMIT_RANGE);
                Objects.requireNonNull(stand.getAttribute(Attribute.WAYPOINT_TRANSMIT_RANGE))
                        .setBaseValue(2.0 * game.community().worldSize().radius());
                stand.setWaypointColor(Color.WHITE);
            });
        }
        showBars();
    }

    private void removeLid(int number) {
        final Block beacon = beacon(number);
        beacon.getRelative(0, 3, 0).setType(Material.AIR);
    }

    /** Removes the boss bars and waypoints. */
    public void close() {
        for (BossBar bar : bars) {
            Bukkit.getOnlinePlayers().forEach(player -> player.hideBossBar(bar));
        }
        for (int number = 1; number <= game.state().locations.size(); number++) {
            final Block beacon = beacon(number);
            beacon.getChunk().setForceLoaded(false);
            waypoints(number).forEach(ArmorStand::remove);
        }
    }

    // ---- Every second ----

    public void second() {
        final ControlPoints points = game.state().controlPoints;
        final List<Event> events = points.tick(game.settings().game(), teamsOn(1), teamsOn(2), livingTeams());
        events.forEach(this::handle);
        showPoint(1);
        if (points.isSecondOpen()) showPoint(2);
        showBars();
        givePerks();
    }

    private Set<Team> teamsOn(int number) {
        final Block beacon = beacon(number);
        final BoundingBox box = new BoundingBox(beacon.getX() - RADIUS, beacon.getY() - 1, beacon.getZ() - RADIUS,
                beacon.getX() + RADIUS + 1, beacon.getY() + 2 * RADIUS, beacon.getZ() + RADIUS + 1);
        final Set<Team> result = EnumSet.noneOf(Team.class);
        for (Player player : beacon.getWorld().getPlayers()) {
            if (player.getGameMode() != GameMode.SPECTATOR && player.getBoundingBox().overlaps(box)) add(result, player);
        }
        return result;
    }

    private Set<Team> livingTeams() {
        final Set<Team> result = EnumSet.noneOf(Team.class);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() != GameMode.SPECTATOR) add(result, player);
        }
        return result;
    }

    private void add(Set<Team> teams, Player player) {
        final Team team = game.scores().teamOf(player);
        if (team != null) teams.add(team);
    }

    private void handle(Event event) {
        switch (event) {
            case Event.Attacked attacked -> announce(attacked.team(), " IS ATTACKING CONTROL POINT " + attacked.point() + "!", "");
            case Event.Abandoned abandoned -> announce(abandoned.team(), " HAS ABANDONED CONTROL POINT " + abandoned.point() + "!", "");
            case Event.PerkReached reached -> {
                announce(reached.team(), " HAS REACHED", " PERK " + reached.perk() + "!");
                Messages.sound(perkSound(reached.perk()));
            }
            case Event.SecondOpened ignored -> {
                Messages.banner(game.community(), "CONTROL POINT 2 IS NOW AVAILABLE!");
                removeLid(2);
            }
            case Event.Captured ignored -> {
                Messages.banner(game.community(), "THE CONTROL POINT HAS BEEN CAPTURED!");
                Messages.title("The Control Point", "has been captured!");
                VictoryRules.captured(game.state().controlPoints.winners(game.settings().game()), game.living())
                        .ifPresent(winner -> game.win(winner, true));
            }
        }
        game.save();
    }

    private static void announce(Team team, String message, String golden) {
        final ComponentBuilder<?, ?> text = Component.text()
                .append(Component.text("TEAM ", NamedTextColor.LIGHT_PURPLE))
                .append(TeamStyle.name(team))
                .append(Component.text(message, NamedTextColor.LIGHT_PURPLE))
                .append(Component.text(golden, NamedTextColor.GOLD));
        Messages.everybody().sendMessage(text.build());
    }

    // ---- Perks ----

    private static String perkSound(int perk) {
        return switch (perk) {
            case 1 -> "minecraft:ambient.basalt_deltas.mood";
            case 2 -> "minecraft:ambient.crimson_forest.mood";
            case 3 -> "minecraft:ambient.warped_forest.mood";
            default -> "minecraft:entity.wither.spawn";
        };
    }

    /** Gives everybody the perks of their team, also players that were not online when the team reached them. */
    private void givePerks() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            final Team team = game.scores().teamOf(player);
            if (team == null) continue;
            final int reached = game.state().controlPoints.perkOf(team);
            for (int perk = game.state().perks.getOrDefault(player.getUniqueId(), 0) + 1; perk <= reached; perk++) {
                givePerk(player, perk);
                game.state().perks.put(player.getUniqueId(), perk);
            }
        }
    }

    private static void givePerk(Player player, int perk) {
        switch (perk) {
            case 1 -> Startup.effect(player, PotionEffectType.SPEED, PERK_SECONDS, 0, true);
            case 2 -> Startup.setAttribute(player, Attribute.SCALE, 0.8);
            case 3 -> Startup.effect(player, PotionEffectType.HASTE, PERK_SECONDS, 2, true);
            case 4 -> Startup.effect(player, PotionEffectType.ABSORPTION, PERK_SECONDS, 1, true);
            default -> { }
        }
    }

    // ---- Display ----

    /** Repairs the beacon, and gives it the color of the leading team. */
    private void showPoint(int number) {
        final Block beacon = beacon(number);
        final Team leader = game.state().controlPoints.leader(number);
        if (leader != null) {
            set(beacon.getRelative(0, 1, 0), TeamStyle.of(leader).glass());
            final Color color = Color.fromRGB(TeamStyle.of(leader).text().value());
            waypoints(number).forEach(stand -> stand.setWaypointColor(color));
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(beacon.getRelative(x, -1, z), Material.EMERALD_BLOCK);
            }
        }
        set(beacon, Material.BEACON);
        protectBeam(beacon, 2);
    }

    private static void set(Block block, Material type) {
        if (block.getType() != type) block.setType(type);
    }

    private void showBars() {
        updateBars();
        Bukkit.getOnlinePlayers().forEach(this::showBars);
    }

    /** Shows the boss bars to a player, if the control points are open. */
    public void showBars(Player player) {
        if (game.isStarted() && game.state().match.seconds() >= game.settings().game().controlPoint()) {
            bars.forEach(player::showBossBar);
        }
    }

    private void updateBars() {
        final ControlPoints points = game.state().controlPoints;
        for (int number = 1; number <= 2; number++) {
            final BossBar bar = bars.get(number - 1);
            final Team leader = points.leader(number);
            bar.name(Component.text(barTitle(number, points.isSecondOpen())));
            bar.color(leader == null ? BossBar.Color.WHITE : TeamStyle.of(leader).bar());
            bar.progress(Math.min(1, (float) points.record(number) / game.settings().game().winningScore()));
        }
    }

    private String barTitle(int number, boolean secondOpen) {
        final ControlPointLocation location = game.state().locations.get(number - 1);
        final String place = location.location() + (isNether(location) ? " (Nether)" : " (Overworld)");
        if (number == 1) return "CP1: " + place;
        return secondOpen ? "CP2: " + place + " - FASTER!!" : "CP2 soon: " + place;
    }

    // ---- Places ----

    private List<ArmorStand> waypoints(int number) {
        final Block beacon = beacon(number);
        final Location middle = beacon.getLocation().add(0.5, 0, 0.5);
        return beacon.getWorld().getNearbyEntitiesByType(ArmorStand.class, middle, 1).stream()
                .filter(stand -> stand.getScoreboardTags().contains(WAYPOINT + number)).toList();
    }

    /** @return whether this block is above or below a beacon, where the light has to pass. */
    public boolean isBeam(Block block) {
        final boolean nether = block.getWorld().getEnvironment() == World.Environment.NETHER;
        return game.community().controlPoints().stream().anyMatch(point -> isNether(point) == nether
                && point.location().x() == block.getX() && point.location().z() == block.getZ());
    }

    private Block beacon(int number) {
        return beacon(game.state().locations.get(number - 1));
    }

    private Block beacon(ControlPointLocation point) {
        World world = game.overworld();
        if (isNether(point)) {
            world = Bukkit.getWorlds().stream().filter(other -> other.getEnvironment() == World.Environment.NETHER).findFirst()
                    .orElseThrow(() -> new IllegalStateException("There is no Nether for the control point at " + point.location() + "."));
        }
        return world.getBlockAt(point.location().x(), point.location().y(), point.location().z());
    }

    private static boolean isNether(ControlPointLocation location) {
        return Building.forBiome(location.biome()) == Building.NETHER;
    }
}
