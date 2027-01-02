package uhc.plugin;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scoreboard.Criteria;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import uhc.core.data.LogEvent;
import uhc.core.rules.Match.Phase;
import uhc.core.rules.Team;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plays matches on a simulated server. */
class GameTest {

    private ServerMock server;
    private UhcPlugin plugin;
    private PlayerMock yellow1;
    private PlayerMock yellow2;
    private PlayerMock blue;

    @BeforeEach
    @SuppressWarnings("unchecked") // For a method of ServerMock
    void startServer() {
        System.setProperty("uhc.data", Path.of("..", "Files", "DIORITE").toString());
        server = MockBukkit.mock(new ServerMock() {
            // MockBukkit does not have these
            @Override
            public void savePlayers() {}

            /** They get the messages to everybody. */
            @Override
            public Iterable<? extends Audience> audiences() {
                return getOnlinePlayers();
            }
        });
        // As high as the real world, with grass at a height of 64
        final WorldMock world = new WorldMock(Material.GRASS_BLOCK, -64, 320, 64) {
            // MockBukkit does not have this
            @Override
            public CompletableFuture<Chunk> getChunkAtAsync(int x, int z, boolean generate, boolean urgent) {
                return CompletableFuture.completedFuture(getChunkAt(x, z));
            }
        };
        world.setName("world");
        server.addWorld(world);
        // MockBukkit cannot make scores that follow a statistic
        for (String name : List.of("Apples", "DamageTaken")) {
            server.getScoreboardManager().getMainScoreboard().registerNewObjective(name, Criteria.DUMMY, Component.text(name));
        }
        plugin = MockBukkit.load(UhcPlugin.class);
        yellow1 = addPlayer("yellow1");
        yellow2 = addPlayer("yellow2");
        blue = addPlayer("blue");
        game().scores().assign(List.of(List.of("yellow1", "yellow2"), List.of("blue")));
    }

    private PlayerMock addPlayer(String name) {
        final PlayerMock player = new PlayerMock(server, name) {
            // MockBukkit does not have this
            @Override
            public Player.Spigot spigot() {
                final PlayerMock self = this;
                return new Player.Spigot() {
                    @Override
                    public void respawn() {
                        self.respawn();
                    }
                };
            }
        };
        server.addPlayer(player);
        return player;
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    private Game game() {
        return plugin.game();
    }

    private void run(String... arguments) {
        new UhcCommand(game()).run(server.getConsoleSender(), arguments);
    }

    /** Moves the clock without running every tick. The time events have their own tests in the core. */
    private void skipTo(int seconds) {
        while (game().state().match.seconds() < seconds) game().state().match.tick(game().settings().game());
    }

    private void kill(PlayerMock victim) {
        victim.setHealth(0);
        server.getScheduler().performTicks(2);
    }

    private void seconds(int seconds) {
        server.getScheduler().performTicks(seconds * 20L);
    }

    @Test
    void startGivesABundleAndSurvival() {
        run("start");
        assertEquals(Phase.RUNNING, game().state().match.phase());
        assertEquals(GameMode.SURVIVAL, blue.getGameMode());
        assertTrue(yellow1.getInventory().contains(Material.YELLOW_BUNDLE));
        assertTrue(blue.getInventory().contains(Material.LIGHT_BLUE_BUNDLE));
    }

    @Test
    void earlyDeathComesBackWithHalfOfTheLowestHealth() {
        run("start");
        yellow1.setHealth(9);
        kill(blue);
        assertEquals(GameMode.SPECTATOR, blue.getGameMode());
        assertEquals(3, game().survivors().size());
        seconds(1);
        assertEquals(GameMode.SURVIVAL, blue.getGameMode());
        assertEquals(5, blue.getHealth());
        assertEquals(Phase.RUNNING, game().state().match.phase());
    }

    @Test
    void playersWhoDieTogetherAllComeBack() {
        run("start");
        yellow1.setHealth(0);
        yellow2.setHealth(0);
        blue.setHealth(0);
        seconds(1);
        for (PlayerMock player : List.of(yellow1, yellow2, blue)) {
            assertEquals(GameMode.SURVIVAL, player.getGameMode(), player.getName());
        }
        assertEquals(Phase.RUNNING, game().state().match.phase());
    }

    @Test
    void lastTeamWinsAfterALateKill() {
        run("start");
        skipTo(1201);
        game().scores().set("Kills", "yellow1", 1);
        kill(blue);
        seconds(1);
        assertTrue(game().state().respawn.isDisabled());
        assertEquals(GameMode.SPECTATOR, blue.getGameMode());
        assertEquals(Phase.VICTORY, game().state().match.phase());
    }

    @Test
    void lostConnectionIsNotADeath() {
        run("start");
        blue.disconnect();
        seconds(10);
        assertEquals(Phase.RUNNING, game().state().match.phase());
        seconds(300);
        assertEquals(Phase.VICTORY, game().state().match.phase());
    }

    /** @return the names of the events in the log from now on, with the player and the time. */
    private List<String> log() {
        final List<String> events = new ArrayList<>();
        plugin.getLogger().addHandler(new Handler() {
            @Override
            public void publish(LogRecord line) {
                LogEvent.parse("[17:14:16] [Server thread/INFO]: [UHC] " + line.getMessage())
                        .ifPresent(event -> events.add(event.name() + " " + event.get("player") + " " + event.get("time")));
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
        return events;
    }

    @Test
    void playerWhoDoesNotComeBackRetires() {
        run("start");
        final List<String> events = log();
        seconds(10);
        yellow2.disconnect();
        seconds(299);
        assertEquals(List.of("leave yellow2 10"), events);
        assertFalse(messages(blue).contains("yellow2 has retired"));
        seconds(10);
        // The time is when they left, not when the countdown ended
        assertEquals(List.of("leave yellow2 10", "retirement yellow2 10"), events);
        assertEquals(1, messages(blue).stream().filter("yellow2 has retired"::equals).count());

        yellow2.reconnect();
        seconds(1);
        assertEquals(GameMode.SPECTATOR, yellow2.getGameMode());
        assertEquals(2, game().survivors().size());
        assertEquals(2, events.size());
    }

    @Test
    void playerWhoComesBackInTimeDoesNotRetire() {
        run("start");
        yellow2.disconnect();
        seconds(290);
        yellow2.reconnect();
        seconds(20);
        assertEquals(GameMode.SURVIVAL, yellow2.getGameMode());
        assertFalse(messages(blue).contains("yellow2 has retired"));
    }

    @Test
    void retirementDropsTheItemsAndPlacesTheHead() {
        run("start");
        game().state().traitors.put(yellow2.getUniqueId(), "yellow2");
        yellow2.getInventory().clear();
        yellow2.getInventory().addItem(ItemStack.of(Material.DIAMOND, 3));
        yellow2.getInventory().setHelmet(ItemStack.of(Material.IRON_HELMET));
        game().tracker().giveBundle(yellow2);
        messages(blue);
        yellow2.disconnect();
        seconds(299);
        assertTrue(drops(yellow2).isEmpty());
        assertTrue(game().state().heads.isEmpty());
        seconds(10);
        // The bundle has the curse of vanishing
        assertEquals(Set.of(ItemStack.of(Material.DIAMOND, 3), ItemStack.of(Material.IRON_HELMET)), drops(yellow2));
        assertEquals(1, game().state().heads.size());
        assertTrue(messages(blue).stream().anyMatch(message -> message.contains("A TRAITOR HAS BEEN ELIMINATED")));

        // Otherwise, the items would exist twice
        yellow2.reconnect();
        assertTrue(yellow2.getInventory().isEmpty());
    }

    private static Set<ItemStack> drops(PlayerMock player) {
        return player.getWorld().getEntitiesByClass(Item.class).stream().map(Item::getItemStack).collect(Collectors.toSet());
    }

    /** The plugin stops before the players leave the server. */
    @Test
    void stoppingTheServerKeepsTheItems() throws IOException {
        run("start");
        game().close();
        final GameState loaded = GameState.load(plugin.getDataPath().resolve("match.json"));
        assertEquals(3, loaded.offline.size());
        loaded.offline.values().forEach(player -> assertEquals("world", player.belongings().world()));
    }

    /** Otherwise, they would come back to life when they join. */
    @Test
    void playerWhoLeavesOnTheDeathScreenCanRetire() {
        run("start");
        yellow2.setHealth(0);
        server.getScheduler().performTicks(2);
        yellow2.disconnect();
        seconds(310);
        assertTrue(game().state().respawning.isEmpty());
        yellow2.reconnect();
        seconds(1);
        assertEquals(GameMode.SPECTATOR, yellow2.getGameMode());
    }

    @Test
    void restartKeepsTheTimeOfLeaving() throws IOException {
        run("start");
        seconds(10);
        yellow2.disconnect();
        seconds(20);
        game().save();
        final GameState loaded = GameState.load(plugin.getDataPath().resolve("match.json"));
        final GameState.Offline player = loaded.offline.get(yellow2.getUniqueId());
        assertEquals(loaded.match.ticks(), player.since());
        assertEquals(10, player.left() / 20);
    }

    private static List<String> messages(PlayerMock player) {
        final List<String> messages = new ArrayList<>();
        for (Component message = player.nextComponentMessage(); message != null; message = player.nextComponentMessage()) {
            messages.add(PlainTextComponentSerializer.plainText().serialize(message));
        }
        return messages;
    }

    @Test
    void victoryShortensTheCountdown() {
        run("start");
        skipTo(1201);
        game().scores().set("Kills", "yellow1", 1);
        yellow2.disconnect();
        seconds(10);
        kill(blue);
        seconds(1);
        assertEquals(Phase.VICTORY, game().state().match.phase());
        assertTrue(messages(yellow1).contains("yellow2 has 30 seconds to return"));
        final List<String> events = log();
        seconds(28);
        assertTrue(events.isEmpty());
        seconds(4);
        assertEquals(List.of("retirement yellow2 1201"), events);
    }

    @Test
    void victoryDoesNotMakeTheCountdownLonger() {
        run("start");
        skipTo(1201);
        game().scores().set("Kills", "yellow1", 1);
        yellow2.disconnect();
        seconds(285);
        kill(blue);
        seconds(1);
        assertEquals(Phase.VICTORY, game().state().match.phase());
        assertTrue(messages(yellow1).stream().anyMatch(message -> message.matches("yellow2 has 1[345] seconds to return")));
        seconds(16);
        assertTrue(messages(yellow1).contains("yellow2 has retired"));
    }

    @Test
    void leavingAfterTheVictoryIsNotARetirement() {
        run("start");
        final List<String> events = log();
        blue.disconnect();
        seconds(310);
        assertEquals(List.of("leave blue 0", "retirement blue 0", "traitors  301", "victory  301"), events.subList(0, 4));
        yellow2.disconnect();
        seconds(310);
        assertEquals(1, events.stream().filter(event -> event.startsWith("retirement")).count());
        assertFalse(game().state().dead.contains(yellow2.getUniqueId()));
    }

    @Test
    void continuesAfterARestart() throws IOException {
        run("start");
        skipTo(1500);
        game().state().traitors.put(yellow1.getUniqueId(), "yellow1");
        game().state().respawn.die(game().settings().game(), 1500, true, false);
        game().save();

        final GameState loaded = GameState.load(plugin.getDataPath().resolve("match.json"));
        assertEquals(1500, loaded.match.seconds());
        assertEquals(Phase.RUNNING, loaded.match.phase());
        assertTrue(loaded.respawn.isDisabled());
        assertEquals("yellow1", loaded.traitors.get(yellow1.getUniqueId()));
        assertEquals(3, loaded.offline.size());
        assertEquals(List.of("blue"), loaded.teams.get(1));
    }

    @Test
    void livingPlayerIsNotASpectatorAfterACrash() {
        run("start");
        blue.disconnect();
        // Minecraft restores the game mode from before the match
        blue.setGameMode(GameMode.SPECTATOR);
        blue.reconnect();
        assertEquals(GameMode.SURVIVAL, blue.getGameMode());
        seconds(1);
        assertEquals(Phase.RUNNING, game().state().match.phase());
    }

    @Test
    void clockWaitsWithoutPlayers() {
        run("start");
        seconds(2);
        List.of(yellow1, yellow2, blue).forEach(PlayerMock::disconnect);
        final long ticks = game().state().match.ticks();
        seconds(10);
        assertEquals(ticks, game().state().match.ticks());
    }

    @Test
    void predictionsEndWithOneTeam() {
        run("predictions");
        assertEquals(Phase.PREDICTIONS, game().state().match.phase());
        yellow1.setHealth(0);
        assertEquals(Phase.PREDICTIONS, game().state().match.phase());
        blue.setHealth(0);
        assertEquals(Phase.LOBBY, game().state().match.phase());
    }

    @Test
    void bannedItemsAreReplaced() {
        run("start");
        final ItemStack bow = ItemStack.of(Material.BOW);
        bow.addUnsafeEnchantment(Enchantment.POWER, 3);
        blue.getInventory().setItemInMainHand(bow);
        yellow1.getInventory().setItemInMainHand(ItemStack.of(Material.WOLF_ARMOR));
        yellow2.getInventory().setItemInMainHand(ItemStack.of(Material.BOW));
        seconds(1);
        assertTrue(blue.getInventory().getItemInMainHand().getEnchantments().isEmpty());
        assertEquals(Material.LEATHER_HORSE_ARMOR, yellow1.getInventory().getItemInMainHand().getType());
        assertEquals(Material.BOW, yellow2.getInventory().getItemInMainHand().getType());
    }

    @Test
    void randomTeamsHaveTheRightSize() {
        run("random", "1");
        for (PlayerMock player : List.of(yellow1, yellow2, blue)) {
            assertEquals(1, game().scores().members(game().scores().teamOf(player)).size());
        }
        run("random", "3");
        assertEquals(3, game().scores().members(Team.YELLOW).size());
    }

    @Test
    void setupIsRefusedDuringAMatch() {
        run("start");
        run("setup");
        run("start");
        assertEquals(Phase.RUNNING, game().state().match.phase());
        run("stop");
        assertFalse(game().isStarted());
    }

    @Test
    void onlyAnAdminCanUseTheStartPotions() {
        for (PlayerMock player : List.of(yellow1, blue)) {
            player.setGameMode(GameMode.CREATIVE);
        }
        yellow1.setOp(true);
        throwPotion(blue);
        assertEquals(Phase.LOBBY, game().state().match.phase());
        throwPotion(yellow1);
        assertEquals(Phase.RUNNING, game().state().match.phase());
    }

    private void throwPotion(PlayerMock player) {
        final ItemStack potion = StartPotion.START.item(game());
        final org.bukkit.entity.ThrownPotion thrown =
                player.getWorld().spawn(player.getLocation(), org.bukkit.entity.SplashPotion.class);
        server.getPluginManager().callEvent(new com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent(player, potion, thrown));
        server.getScheduler().performTicks(2);
    }

    @Test
    void traitorsWinWhenNobodyElseIsLeft() {
        run("start");
        skipTo(1201);
        game().state().traitors.put(blue.getUniqueId(), "blue");
        game().scores().set("Kills", "blue", 1);
        kill(yellow1);
        kill(yellow2);
        seconds(1);
        assertEquals(Phase.VICTORY, game().state().match.phase());
        assertEquals(GameMode.SPECTATOR, yellow1.getGameMode());
    }

    @Test
    void deadPlayerStaysDeadAfterJoiningAgain() {
        run("start");
        skipTo(1201);
        game().scores().set("Kills", "yellow1", 1);
        yellow2.setHealth(0);
        yellow2.disconnect();
        server.getScheduler().performTicks(2);
        assertEquals(2, game().survivors().size());
        yellow2.reconnect();
        assertEquals(GameMode.SPECTATOR, yellow2.getGameMode());
    }
}
