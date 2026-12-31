package uhc.plugin.feature;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Jukebox;
import org.bukkit.block.Sign;
import org.bukkit.block.data.type.WallSign;
import org.bukkit.block.sign.Side;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import uhc.core.rules.Match;
import uhc.core.rules.Match.Phase;
import uhc.core.rules.Predictions;
import uhc.core.rules.Predictions.Participant;
import uhc.core.rules.Team;
import uhc.core.rules.WorldSize;
import uhc.plugin.Game;
import uhc.plugin.Messages;
import uhc.plugin.StartPotion;
import uhc.plugin.TeamStyle;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Everything from an empty world to the start of the match. */
public final class Startup {

    private static final String FIREWORK = "summon minecraft:firework_rocket ~ ~ ~ {Glowing:1b,LifeTime:20,Life:0,FireworksItem:"
            + "{id:\"minecraft:firework_rocket\",count:1,components:{\"minecraft:fireworks\":{flight_duration:1b,"
            + "explosions:[{shape:\"star\",has_trail:0b,has_twinkle:0b,colors:[I;16777215]}]}}}}";

    private final Game game;

    public Startup(Game game) {
        this.game = game;
    }

    // ---- World ----

    /** Sets the rules that never change, and builds the room where players join. */
    public void prepareWorld() {
        for (World world : Bukkit.getWorlds()) {
            world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, false);
            world.setGameRule(GameRules.IMMEDIATE_RESPAWN, true);
            world.setGameRule(GameRules.SPAWN_PATROLS, false);
            world.setGameRule(GameRules.SPAWN_MOBS, false);
            world.setGameRule(GameRules.ADVANCE_WEATHER, false);
            world.setGameRule(GameRules.RESPAWN_RADIUS, 0);
            world.setDifficulty(Difficulty.HARD);
        }
        Bukkit.setDefaultGameMode(GameMode.ADVENTURE);

        final World world = game.overworld();
        world.setSpawnLocation(0, 221, 0);
        for (int x = -6; x <= 6; x++) {
            for (int y = 220; y <= 226; y++) {
                for (int z = -6; z <= 6; z++) {
                    final boolean inside = Math.abs(x) < 6 && Math.abs(z) < 6 && y > 220;
                    world.getBlockAt(x, y, z).setType(inside ? Material.AIR : Material.BARRIER, false);
                }
            }
        }
        placeSign(world.getBlockAt(0, 222, -5));
    }

    private static void placeSign(Block block) {
        block.setType(Material.CHERRY_WALL_SIGN, false);
        if (block.getBlockData() instanceof WallSign data) {
            data.setFacing(BlockFace.SOUTH);
            block.setBlockData(data, false);
        }
        if (block.getState() instanceof Sign sign) {
            sign.getSide(Side.FRONT).line(0, Component.text("In remembrance").clickEvent(ClickEvent.runCommand(FIREWORK)));
            sign.getSide(Side.FRONT).line(1, Component.text("of our"));
            sign.getSide(Side.FRONT).line(2, Component.text("Command Center"));
            sign.getSide(Side.FRONT).line(3, Component.text("2014-2025"));
            sign.getSide(Side.BACK).line(0, Component.text("You have"));
            sign.getSide(Side.BACK).line(1, Component.text("angered"));
            sign.getSide(Side.BACK).line(2, Component.text("the Gods!"));
            sign.update(true, false);
        }
    }

    // ---- Steps ----

    /** Resets everything to the state before the match. This was called Developer Mode. */
    public void setup(Player admin) {
        requireNotStarted();
        game.reset();
        prepareWorld();
        for (World world : Bukkit.getWorlds()) {
            setLobbyRules(world, true);
            world.setGameRule(GameRules.RAIDS, false);
            world.setGameRule(GameRules.SPAWN_PHANTOMS, false);
        }
        final World world = game.overworld();
        world.setTime(0);
        world.getWorldBorder().setCenter(0, 0);
        world.getWorldBorder().setSize(2.0 * worldSize().radius());
        placeJukebox();

        game.scores().reset(game.community(), game.settings().game());
        for (Player player : Bukkit.getOnlinePlayers()) {
            setAttribute(player, Attribute.SCALE, 1);
            setAttribute(player, Attribute.WAYPOINT_TRANSMIT_RANGE, 0);
            player.clearActivePotionEffects();
        }
        if (admin != null) {
            admin.setGameMode(GameMode.CREATIVE);
            StartPotion.giveAll(admin, game);
        }

        final List<uhc.core.data.ControlPointLocation> locations = new ArrayList<>(game.community().controlPoints());
        Collections.shuffle(locations);
        game.state().locations = new ArrayList<>(locations.subList(0, 2));
        game.save();
        game.controlPoints().build(locations);
    }

    private void placeJukebox() {
        final Block block = start().getBlock();
        block.setType(Material.JUKEBOX);
        final BlockState state = block.getState();
        if (state instanceof Jukebox jukebox) {
            jukebox.setRecord(ItemStack.of(Material.MUSIC_DISC_STAL));
            jukebox.update(true);
        }
    }

    /** Puts everybody on the team that was made by the team generator. */
    public void assignTeams() throws IOException {
        requireNotStarted();
        game.scores().assign(game.community().files().readTeams());
    }

    /** Divides all online players without a look at their rank. */
    public void assignRandomTeams(int size) {
        requireNotStarted();
        final List<String> names = new ArrayList<>(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
        Collections.shuffle(names);
        final List<Collection<String>> teams = new ArrayList<>();
        for (int i = 0; i < names.size() && teams.size() < Team.values().length; i += size) {
            teams.add(names.subList(i, Math.min(i + size, names.size())));
        }
        game.scores().assign(teams);
    }

    /** Eliminates random players until one team is left, which is the predicted winner. */
    public void startPredictions() {
        requireNotStarted();
        final List<Participant> participants = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            final Team team = game.scores().teamOf(player);
            if (team != null) participants.add(new Participant(player.getUniqueId(), player.getName(), team));
        }
        game.state().predictions.start(participants);
        game.state().match.prepare(Phase.PREDICTIONS);
        // Dead players come back in the same room, so everybody can follow it
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.teleport(game.overworld().getSpawnLocation().add(0.5, 0, 0.5));
        }
        Messages.banner(game.community(), "PREDICTIONS STARTED! GOOD LUCK");
        game.save();
    }

    /** Is called every tick during the predictions. */
    public void tickPredictions() {
        final Predictions predictions = game.state().predictions;
        predictions.tick(game.settings().game(), ThreadLocalRandom.current()).ifPresent(loser -> {
            eliminate(loser);
            game.save();
        });
        if (!predictions.isDecided()) return;

        game.state().match.prepare(Phase.LOBBY);
        predictions.winner().ifPresent(team -> Messages.banner(game.community(), TeamStyle.name(team)
                .append(Component.text(" WILL WIN THE SEASON!", NamedTextColor.LIGHT_PURPLE))));
        game.save();
    }

    private static void eliminate(Participant loser) {
        final Player player = Bukkit.getPlayer(loser.id());
        if (player == null || player.isDead()) {
            // There is no death message for somebody who lost the connection, or who did not respawn yet
            Messages.everybody().sendMessage(Component.text(loser.name() + " died"));
        } else {
            player.setHealth(0);
        }
    }

    /** Gathers everybody, so that they can go to the voice channel of their team. */
    public void gather() {
        game.state().match.prepare(Phase.READY);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.teleport(start().add(0.5, 0, 0.5));
            effect(player, PotionEffectType.RESISTANCE, 99999, 4, false);
        }
        game.scores().setForEverybody("Kills", 0);
        game.save();
    }

    public void spread() {
        requireNotStarted();
        final WorldSize size = worldSize();
        game.command("execute in minecraft:overworld run spreadplayers 0 0 " + size.spreadDistance() + " " + size.startRange() + " true @a");
    }

    /** Changes the rules from the lobby to those of the match. */
    public void enableSurvival() {
        game.state().match.prepare(Phase.READY);
        for (World world : Bukkit.getWorlds()) {
            setLobbyRules(world, false);
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.getEnderChest().clear();
            player.undiscoverRecipe(org.bukkit.NamespacedKey.fromString("uhc:dragon_head"));
            player.removePotionEffect(PotionEffectType.RESISTANCE);
        }
        game.scores().setForEverybody("DamageTaken", 0);
        game.save();
    }

    public void startMatch() {
        game.state().match.start();
        game.overworld().setTime(0);
        for (Player player : Bukkit.getOnlinePlayers()) {
            effect(player, PotionEffectType.REGENERATION, 1, 255, true);
            effect(player, PotionEffectType.SATURATION, 1, 255, true);
            effect(player, PotionEffectType.RESISTANCE, 20 * 60, 2, false);
            player.getInventory().clear();
            player.setItemOnCursor(null);
            player.setGameMode(GameMode.SURVIVAL);
            player.setLevel(0);
            player.setExp(0);
            game.tracker().giveBundle(player);
        }
        game.command("advancement revoke @a everything");
        for (World world : Bukkit.getWorlds()) {
            world.getEntitiesByClass(Item.class).forEach(Item::remove);
        }
        Messages.longTitle("Game Starting Now!", Component.text("World size: ±" + worldSize().radius() + " blocks", NamedTextColor.LIGHT_PURPLE));
        Bukkit.savePlayers();
        game.save();
    }

    // ---- During the match ----

    public void showPvpMessage() {
        Messages.everybody().sendMessage(Component.text("PVP IS NOT ALLOWED UNTIL DAY 2!", NamedTextColor.GRAY));
    }

    public void startEternalDay() {
        Messages.banner(game.community(), "DAY TIME HAS ARRIVED & ETERNAL DAY ENABLED!");
        game.overworld().setGameRule(GameRules.ADVANCE_TIME, false);
    }

    // ---- Help ----

    private static void setLobbyRules(World world, boolean lobby) {
        world.setGameRule(GameRules.COMMAND_BLOCK_OUTPUT, lobby);
        world.setGameRule(GameRules.KEEP_INVENTORY, lobby);
        world.setGameRule(GameRules.ADVANCE_TIME, !lobby);
        world.setGameRule(GameRules.SPAWN_MOBS, !lobby);
        world.setGameRule(GameRules.BLOCK_DROPS, !lobby);
        world.setGameRule(GameRules.DROWNING_DAMAGE, !lobby);
        world.setGameRule(GameRules.FALL_DAMAGE, !lobby);
        world.setGameRule(GameRules.FIRE_DAMAGE, !lobby);
        world.setGameRule(GameRules.IMMEDIATE_RESPAWN, true);
    }

    private void requireNotStarted() {
        if (game.isStarted()) {
            throw new IllegalStateException("The match has already started. Use /uhc stop first.");
        }
    }

    private WorldSize worldSize() {
        return game.community().worldSize();
    }

    private Location start() {
        final uhc.core.data.Location start = game.community().settings().start();
        return new Location(game.overworld(), start.x(), start.y(), start.z());
    }

    static void effect(Player player, PotionEffectType type, int seconds, int amplifier, boolean particles) {
        player.addPotionEffect(new PotionEffect(type, seconds * Match.TICKS_PER_SECOND, amplifier, false, particles));
    }

    static void setAttribute(Player player, Attribute attribute, double value) {
        final AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }
}
