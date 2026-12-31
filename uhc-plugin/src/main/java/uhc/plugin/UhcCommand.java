package uhc.plugin;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import uhc.core.data.CommunityFiles;
import uhc.core.rules.Team;
import uhc.plugin.feature.Fun;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** The command {@code /uhc}, with which an admin runs a season. */
public final class UhcCommand implements BasicCommand {

    public static final String PERMISSION = "uhc.admin";

    private static final List<String> ACTIONS = List.of("setup", "teams", "random", "predictions", "calls", "spread", "survival",
            "start", "stop", "status", "reload", "fun");
    private static final List<String> FUN = List.of("battle_royale", "god_mode", "equip_gear");
    private static final int MAXIMUM_RANDOM_SIZE = 8;

    private final Game game;
    private final Fun fun;

    public UhcCommand(Game game) {
        this.game = game;
        this.fun = new Fun(game);
    }

    @Override
    public void execute(CommandSourceStack source, String[] arguments) {
        run(source.getSender(), arguments);
    }

    /** Runs an action, and tells the admin what happened. */
    public void run(CommandSender sender, String... arguments) {
        try {
            final String result = act(sender, arguments);
            sender.sendMessage(Component.text(result, NamedTextColor.GREEN));
            game.plugin().getLogger().info(sender.getName() + ": /uhc " + String.join(" ", arguments));
        } catch (IOException | IllegalStateException | IllegalArgumentException e) {
            sender.sendMessage(Component.text(String.valueOf(e.getMessage()), NamedTextColor.RED));
        }
    }

    private String act(CommandSender sender, String[] arguments) throws IOException {
        switch (arguments.length == 0 ? "" : arguments[0].toLowerCase(Locale.ROOT)) {
            case "setup" -> {
                game.startup().setup(sender instanceof Player player ? player : null);
                return "Everything is reset. The control points are being built.";
            }
            case "teams" -> {
                game.startup().assignTeams();
                return "The generated teams are assigned.";
            }
            case "random" -> {
                game.startup().assignRandomTeams(readSize(arguments));
                return "Random teams are assigned.";
            }
            case "predictions" -> {
                game.startup().startPredictions();
                return "The predictions have started.";
            }
            case "calls" -> {
                game.startup().gather();
                return "Everybody is at the starting point.";
            }
            case "spread" -> {
                game.startup().spread();
                return "The teams are spread across the map.";
            }
            case "survival" -> {
                game.startup().enableSurvival();
                return "The rules of the match are set.";
            }
            case "start" -> {
                game.startup().startMatch();
                return "The match has started. Good luck!";
            }
            case "stop" -> {
                game.reset();
                return "The match has stopped. Use /uhc setup for a new one.";
            }
            case "status" -> {
                return status();
            }
            case "reload" -> {
                game.setCommunity(Community.read(new CommunityFiles(game.settings().communityFolder())));
                return "The files of the community are loaded again.";
            }
            case "fun" -> {
                return fun(sender, arguments.length > 1 ? arguments[1] : "");
            }
            default -> throw new IllegalArgumentException("Use /uhc with one of: " + String.join(", ", ACTIONS) + ".");
        }
    }

    private static int readSize(String[] arguments) {
        try {
            final int size = Integer.parseInt(arguments.length > 1 ? arguments[1] : "");
            if (size >= 1 && size <= MAXIMUM_RANDOM_SIZE) return size;
        } catch (NumberFormatException e) {
            // The message below explains what is needed
        }
        throw new IllegalArgumentException("Use /uhc random <size>, with a size from 1 to " + MAXIMUM_RANDOM_SIZE + ".");
    }

    private String fun(CommandSender sender, String action) {
        switch (action) {
            case "battle_royale" -> fun.battleRoyale();
            case "equip_gear" -> fun.equipGear();
            case "god_mode" -> {
                if (!(sender instanceof Player player)) throw new IllegalArgumentException("Only a player can use this.");
                fun.godMode(player);
            }
            default -> throw new IllegalArgumentException("Use /uhc fun with one of: " + String.join(", ", FUN) + ".");
        }
        return "Have fun!";
    }

    private String status() {
        final GameState state = game.state();
        final StringBuilder text = new StringBuilder("Phase: " + state.match.phase()
                + String.format(Locale.ROOT, ", time: %d:%02d", state.match.seconds() / 60, state.match.seconds() % 60)
                + ", alive: " + game.survivors().size()
                + ", traitors: " + state.traitors.size()
                + ", respawning: " + (state.respawn.isDisabled() ? "off" : "on")
                + ", second control point: " + (state.controlPoints.isSecondOpen() ? "open" : "closed"));
        for (Team team : Team.values()) {
            final Collection<String> members = game.scores().members(team);
            if (!members.isEmpty()) {
                text.append("\n").append(team.title()).append(" (").append(state.controlPoints.total(team)).append("): ")
                        .append(String.join(", ", members));
            }
        }
        return text.toString();
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] arguments) {
        final String last = arguments.length == 0 ? "" : arguments[arguments.length - 1].toLowerCase(Locale.ROOT);
        final Stream<String> options = switch (arguments.length) {
            case 0, 1 -> ACTIONS.stream();
            case 2 -> switch (arguments[0]) {
                case "fun" -> FUN.stream();
                case "random" -> Stream.iterate(1, size -> size <= MAXIMUM_RANDOM_SIZE, size -> size + 1).map(String::valueOf);
                default -> Stream.of();
            };
            default -> Stream.of();
        };
        return options.filter(option -> option.startsWith(last)).toList();
    }

    @Override
    public String permission() {
        return PERMISSION;
    }
}
