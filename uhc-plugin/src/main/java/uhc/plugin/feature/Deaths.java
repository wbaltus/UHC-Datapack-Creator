package uhc.plugin.feature;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import uhc.core.rules.RespawnRules;
import uhc.core.rules.Team;
import uhc.core.rules.WorldSize;
import uhc.plugin.Game;
import uhc.plugin.GameState.Offline;
import uhc.plugin.MatchLog.Cause;
import uhc.plugin.Messages;
import uhc.plugin.TeamStyle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** What happens when a player dies or retires, and how they come back. */
public final class Deaths {

    private static final int RESPAWN_TICKS = 5;
    private static final String DEATH_SOUND = "minecraft:entity.lightning_bolt.thunder";

    private final Game game;

    public Deaths(Game game) {
        this.game = game;
    }

    /** Handles a death, one tick after it happened. Minecraft has then counted the kill and dropped the items. */
    public void died(Player player, Cause cause, Location place) {
        final int seconds = game.state().match.seconds();
        final boolean traitor = game.state().traitors.containsKey(player.getUniqueId());
        final boolean anyKill = cause.killer() != null || Bukkit.getOnlinePlayers().stream().anyMatch(other -> game.scores().get("Kills", other.getName()) > 0);
        final boolean wasDisabled = game.state().respawn.isDisabled();

        Messages.sound(DEATH_SOUND);
        player.setGameMode(GameMode.SPECTATOR);
        final boolean comesBack = game.state().respawn.die(game.settings().game(), seconds, anyKill, traitor);
        game.log().died(player, cause, comesBack);
        if (comesBack) {
            game.state().respawning.put(player.getUniqueId(), game.state().match.ticks() + RESPAWN_TICKS);
        } else {
            game.state().dead.add(player.getUniqueId());
            game.state().offline.remove(player.getUniqueId());
            game.heads().place(player, place);
        }
        if (!wasDisabled && game.state().respawn.isDisabled()) {
            Bukkit.getWorlds().forEach(world -> world.setGameRule(GameRules.IMMEDIATE_RESPAWN, false));
        }
        if (seconds < game.settings().game().respawnTime()) {
            // Kills on the first day are not allowed, so they do not count
            game.scores().setForEverybody("Kills", 0);
        }
        if (traitor) {
            Messages.lines(Component.text("A TRAITOR HAS BEEN ELIMINATED", NamedTextColor.RED), Component.text("WELL DONE", NamedTextColor.GOLD));
        }
        game.save();
    }

    /**
     * Players who left before the victory and did not come back in time are out of the match. If they join again, they are a spectator.
     * After the victory, players can leave because the season is decided, so that is not a retirement.
     */
    public void retirePlayers() {
        final Map<UUID, Offline> retired = new LinkedHashMap<>(game.state().offline);
        retired.values().removeIf(player -> !game.isAwayTooLong(player) || player.left() >= game.state().victoryAt);
        if (retired.isEmpty()) return;
        retired.forEach((id, player) -> {
            game.state().dead.add(id);
            game.state().offline.remove(id);
            game.state().respawning.remove(id);
            game.log().retired(player.name(), player.left());
            final Team team = game.scores().teamOf(player.name());
            Messages.everybody().sendMessage(Component.text()
                    .append(Component.text(player.name(), team == null ? NamedTextColor.WHITE : TeamStyle.of(team).text()))
                    .append(Component.text(" has retired", NamedTextColor.WHITE)));
        });
        Messages.sound(DEATH_SOUND);
        game.save();
    }

    /** Brings back everybody whose time has come. Players without a connection come back when they join again. */
    public void respawnPlayers() {
        if (game.state().respawning.isEmpty()) return;
        final List<Player> ready = new ArrayList<>();
        game.state().respawning.forEach((id, tick) -> {
            final Player player = Bukkit.getPlayer(id);
            if (player != null && tick <= game.state().match.ticks()) ready.add(player);
        });
        for (Player player : ready) {
            respawn(player);
        }
        if (!ready.isEmpty()) game.save();
    }

    private void respawn(Player player) {
        if (player.isDead()) {
            player.spigot().respawn();
        }
        final int health = RespawnRules.healthAfterRespawn(lowestHealth());
        final Team team = game.scores().teamOf(player);
        final List<Player> teammates = team == null ? List.of() : game.activeMembers(team);
        if (teammates.isEmpty()) {
            final WorldSize size = game.community().worldSize();
            game.command("execute in minecraft:overworld run spreadplayers 0 0 " + size.spreadDistance() + " " + size.respawnRange()
                    + " false " + player.getName());
        } else {
            player.teleport(teammates.get(ThreadLocalRandom.current().nextInt(teammates.size())));
        }
        game.state().respawning.remove(player.getUniqueId());
        player.setGameMode(GameMode.SURVIVAL);
        player.setHealth(health);
        game.tracker().giveBundle(player);
    }

    /** @return the lowest health of all players that are playing. The death screen and spectators do not count. */
    private static int lowestHealth() {
        return Bukkit.getOnlinePlayers().stream()
                .filter(player -> player.getGameMode() != GameMode.SPECTATOR && !player.isDead())
                .mapToInt(player -> (int) Math.ceil(player.getHealth() + player.getAbsorptionAmount()))
                .min().orElse(20);
    }
}
