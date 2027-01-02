package uhc.plugin;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import uhc.core.data.LogEvent;
import uhc.core.rules.Match.Phase;
import uhc.core.rules.Team;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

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
    void startServer() {
        System.setProperty("uhc.data", Path.of("..", "Files", "DIORITE").toString());
        server = MockBukkit.mock();
        server.addSimpleWorld("world");
        plugin = MockBukkit.load(UhcPlugin.class);
        yellow1 = server.addPlayer("yellow1");
        yellow2 = server.addPlayer("yellow2");
        blue = server.addPlayer("blue");
        game().scores().assign(List.of(List.of("yellow1", "yellow2"), List.of("blue")));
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
            assertEquals(10, player.getHealth(), player.getName());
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

    /** @return the names of the events in the log from now on, with the player. */
    private List<String> log() {
        final List<String> events = new ArrayList<>();
        plugin.getLogger().addHandler(new Handler() {
            @Override
            public void publish(LogRecord line) {
                LogEvent.parse("[17:14:16] [Server thread/INFO]: [UHC] " + line.getMessage())
                        .ifPresent(event -> events.add(event.name() + " " + event.get("player")));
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
        yellow2.disconnect();
        seconds(299);
        assertEquals(List.of("leave yellow2"), events);
        seconds(10);
        assertEquals(List.of("leave yellow2", "retirement yellow2"), events);
        // They can still continue, and retire again
        yellow2.reconnect();
        yellow2.disconnect();
        seconds(310);
        assertEquals(List.of("leave yellow2", "retirement yellow2", "join yellow2", "leave yellow2", "retirement yellow2"), events);
        assertEquals(Phase.RUNNING, game().state().match.phase());
    }

    @Test
    void leavingAfterTheVictoryIsNotARetirement() {
        run("start");
        final List<String> events = log();
        blue.disconnect();
        seconds(310);
        assertEquals(List.of("leave blue", "retirement blue", "traitors ", "victory "), events);
        yellow2.disconnect();
        seconds(310);
        assertEquals("leave yellow2", events.getLast());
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
