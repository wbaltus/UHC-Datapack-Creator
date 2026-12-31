package uhc.plugin.feature;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import uhc.core.rules.IronManRules;
import uhc.core.rules.Match.Phase;
import uhc.core.rules.Team;
import uhc.core.rules.VictoryRules;
import uhc.core.rules.VictoryRules.Winner;
import uhc.plugin.Game;
import uhc.plugin.Game.Survivor;
import uhc.plugin.Messages;
import uhc.plugin.TeamStyle;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** The iron man, the victory and the death match. */
public final class Ending {

    private static final int DEATH_MATCH_SECONDS = 180;

    private final Game game;

    public Ending(Game game) {
        this.game = game;
    }

    // ---- Iron man ----

    public void checkIronMan() {
        if (game.state().ironMan == null) {
            IronManRules.duringMatch(undamaged()).ifPresent(this::announceIronMan);
        }
    }

    private List<String> undamaged() {
        return game.survivors().stream().map(Survivor::name)
                .filter(name -> game.scores().get("DamageTaken", name) <= game.settings().game().ironManDamage())
                .toList();
    }

    private void announceIronMan(String name) {
        final Team team = game.scores().teamOf(name);
        Messages.everybody().sendMessage(Component.text()
                .append(Component.text(name, team == null ? NamedTextColor.WHITE : TeamStyle.of(team).text()))
                .append(Component.text(" is S" + game.community().settings().season() + " iron man!", NamedTextColor.WHITE)));
        game.state().ironMan = name;
        game.log().ironMan(name);
    }

    // ---- Victory ----

    public void checkLastAlive() {
        if (game.state().match.phase() == Phase.RUNNING) {
            VictoryRules.lastAlive(game.living()).ifPresent(winner -> game.win(winner, false));
        }
    }

    public void win(Winner winner, boolean captured) {
        if (!game.state().match.win(game.settings().game(), game.survivors().size())) return;
        game.log().won(winner, captured);
        if (winner.isTraitors()) {
            Messages.banner(game.community(), "TRAITOR VICTORY HAS BEEN ACHIEVED! " + deathMatchTime());
            Messages.title("Traitors Win", "ggez");
        } else {
            Messages.banner(game.community(), TeamStyle.name(winner.team())
                    .append(Component.text(" TEAM VICTORY HAS BEEN ACHIEVED! " + deathMatchTime(), NamedTextColor.LIGHT_PURPLE)));
            Messages.title(winner.team().title().toUpperCase(Locale.ROOT) + " team victory", "has been achieved!");
        }
        IronManRules.afterVictory(undamaged(), Optional.ofNullable(game.state().ironMan)).forEach(this::announceIronMan);
    }

    private String deathMatchTime() {
        return game.settings().game().deathMatchDelay() / 60 + " MINUTES UNTIL THE FINAL DEATHMATCH";
    }

    // ---- Death match ----

    public void showMinutesLeft(int minutes) {
        Messages.banner(game.community(), minutes + " MINUTE(S) REMAINING");
        Messages.title(minutes + " minute(s) remaining", "");
    }

    public void startDeathMatch() {
        game.overworld().getWorldBorder().setSize(400);
        game.command("execute in minecraft:overworld run worldborder set 20 " + DEATH_MATCH_SECONDS + "s");
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() != GameMode.SPECTATOR) player.teleport(new Location(game.overworld(), 3, 153, 3));
        }
        game.command("execute in minecraft:overworld run spreadplayers 0 0 75 150 true @a[gamemode=!spectator,team=!]");
    }
}
