package uhc.plugin.feature;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import uhc.core.data.PlayerData;
import uhc.core.rules.Team;
import uhc.core.rules.TraitorSelector;
import uhc.core.rules.TraitorSelector.Candidate;
import uhc.plugin.Community;
import uhc.plugin.Game;
import uhc.plugin.Messages;
import uhc.plugin.TeamStyle;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/** Chooses the traitors, and shows them who they are. */
public final class Traitors {

    private final Game game;

    public Traitors(Game game) {
        this.game = game;
    }

    public void choose() {
        final Community community = game.community();
        final List<Candidate> candidates = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR) continue;
            final Optional<PlayerData> data = community.player(player.getName());
            candidates.add(new Candidate(player.getName(), game.scores().teamOf(player),
                    data.map(PlayerData::rank).orElse(0), data.map(PlayerData::lastTraitor).orElse(0.0)));
        }
        final TraitorSelector selector = new TraitorSelector(game.settings().game().traitorMode(),
                community.settings().minTraitorRank(), community.firstWaitingSeason(), ThreadLocalRandom.current());
        for (Candidate traitor : selector.select(candidates)) {
            final Player player = Bukkit.getPlayerExact(traitor.name());
            if (player != null) game.state().traitors.put(player.getUniqueId(), player.getName());
        }

        final Component message = Component.text()
                .color(NamedTextColor.RED).decorate(TextDecoration.ITALIC)
                .append(Component.text("You feel like betrayal today. You have become a Traitor. Your faction consists of: "))
                .append(faction())
                .append(Component.text("."))
                .build();
        forEachTraitor(player -> player.sendMessage(message));
        Messages.everybody().showTitle(Title.title(
                Component.text("A Traitor Faction", NamedTextColor.RED, TextDecoration.BOLD),
                Component.text("has been founded!", NamedTextColor.DARK_RED, TextDecoration.BOLD)));
    }

    /** Shows the traitors above their hotbar who is in the faction. Call this every second. */
    public void showFaction() {
        if (game.state().traitors.isEmpty()) return;
        final Component message = Component.text()
                .append(Component.text(">>> ", NamedTextColor.GOLD))
                .append(Component.text("Traitor Faction: ", NamedTextColor.LIGHT_PURPLE))
                .append(faction())
                .append(Component.text(" <<<", NamedTextColor.GOLD))
                .build();
        forEachTraitor(player -> player.sendActionBar(message));
    }

    private void forEachTraitor(Consumer<Player> action) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (game.state().traitors.containsKey(player.getUniqueId())) action.accept(player);
        }
    }

    private Component faction() {
        final List<Component> names = new ArrayList<>();
        for (String name : game.state().traitors.values()) {
            final Team team = game.scores().teamOf(name);
            names.add(Component.text(name, team == null ? NamedTextColor.WHITE : TeamStyle.of(team).text()));
        }
        return Component.join(JoinConfiguration.separator(Component.text(", ", NamedTextColor.GRAY)), names);
    }
}
