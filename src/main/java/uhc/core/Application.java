package uhc.core;

import uhc.components.functions.FunctionPath;
import uhc.data.files.CommunityFiles;
import uhc.functions.care_packages.SupplyDrop;
import uhc.functions.startup.TeamsFunction;
import uhc.game.CommunityMode;
import uhc.game.GameOptions;
import uhc.game.GameSession;
import uhc.game.control_points.ControlPointRegistry;
import uhc.game.player.PlayerData;
import uhc.game.player.PlayerRegistry;
import uhc.game.world.WorldData;
import uhc.menu.Menu;
import uhc.server.Plugin;
import uhc.server.PluginInstaller;
import uhc.server.ServerFiles;
import uhc.statistics.LiveTeamView;
import uhc.team.TeamGenerator;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Scanner;

/**
 * The steps of the program: load the data of a community, prepare the server and make the datapack.
 */
public class Application implements Menu.Actions {

    /** An overview of the loot for people. Minecraft ignores it, because it is not in the data folder. */
    private static final String RATES_FILE = "supply_drop_rates.txt";

    private final ServerFiles serverFiles = new ServerFiles();
    private CommunityMode mode = CommunityMode.DIORITE;
    /** The window that shows how the last teams were created. */
    private LiveTeamView teamView;

    /**
     * Makes the datapack, and then shows the menu or generates teams.
     *
     * @param args without arguments the menu is shown. Otherwise, teams are generated automatically, and {@code -y}
     *             as the first argument also saves who played together to the official files.
     */
    public void run(String[] args) throws IOException {
        generate(mode);
        if (args.length == 0) {
            new Menu(this).run();
            closeTeamView();
        } else {
            writeTeams(new TeamGenerator(GameSession.current()).runAutomatic(args[0].equals("-y")));
        }
    }

    @Override
    public CommunityMode getMode() {
        return mode;
    }

    @Override
    public void generate(CommunityMode newMode) throws IOException {
        final GameSession session = loadData(newMode);
        mode = newMode;

        serverFiles.writeProperties(session);
        new PluginInstaller().install(Plugin.ALL);
        serverFiles.copyStructures();

        new Generator()
                .keep(DatapackConfig.CUSTOM_NAMESPACE, "function", FunctionPath.TEAMS.getPath() + ".mcfunction")
                .generate(DatapackFactory.create(), serverFiles.getDatapackFolder(session));
        if (GameOptions.CARE_PACKAGES) {
            Files.writeString(serverFiles.getDatapackFolder(session).resolve(RATES_FILE), SupplyDrop.create().describeRates());
        }
        System.out.println("Datapack created");
    }

    @Override
    public void generateTeams(Scanner scanner) throws IOException {
        final TeamGenerator generator = new TeamGenerator(GameSession.current());
        closeTeamView();
        teamView = new LiveTeamView();
        try {
            writeTeams(generator.runInteractive(scanner, teamView));
        } finally {
            teamView.releaseForeground();
        }
    }

    private void closeTeamView() {
        if (teamView != null) {
            teamView.close();
        }
    }

    private GameSession loadData(CommunityMode newMode) throws IOException {
        final CommunityFiles files = new CommunityFiles(newMode);
        PlayerRegistry.load(files.readPlayers());
        WorldData.calculateWorldSize(PlayerRegistry.getParticipating().size());
        ControlPointRegistry.load(files.readControlPoints());
        return GameSession.load(newMode);
    }

    /** Adds the function that puts the players on their teams to the datapack. */
    private void writeTeams(List<List<PlayerData>> teams) throws IOException {
        final Datapack datapack = new Datapack();
        final Namespace namespace = datapack.getOrCreateNamespace(DatapackConfig.CUSTOM_NAMESPACE);
        new TeamsFunction(teams).register(datapack, namespace);

        final Generator generator = new Generator();
        for (List<DatapackComponent> components : namespace.getComponentsByCategory().values()) {
            for (DatapackComponent component : components) {
                generator.generateSingle(component, namespace.getName(), serverFiles.getDatapackFolder(GameSession.current()));
            }
        }
    }
}
