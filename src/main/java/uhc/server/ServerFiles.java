package uhc.server;

import uhc.core.DatapackConfig;
import uhc.game.GameOptions;
import uhc.game.GameSession;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

/**
 * Prepares the {@code Server} folder: the settings, the plugins and the structures of the world.
 */
public final class ServerFiles {

    private static final Path SERVER = Path.of("Server");
    private static final Path PROPERTIES = SERVER.resolve("server.properties");
    private static final Path GENERATED_SOURCE = Path.of("generated");

    /** The world in which every season is played. */
    private static final long WORLD_SEED = -526304471L;
    private static final int MAX_PLAYERS = 50;

    private final ServerProperties properties = new ServerProperties();

    /** Writes the server settings for this session. */
    public void writeProperties(GameSession session) throws IOException {
        properties.set("difficulty", "hard");
        properties.set("enable-command-block", true);
        properties.set("gamemode", "adventure");
        properties.set("level-seed", WORLD_SEED);
        properties.set("max-players", MAX_PLAYERS);
        properties.set("motd", session.getCommunityName() + " UHC S" + session.getUhcNumber());
        properties.set("simulation-distance", 5);
        properties.set("spawn-protection", 0);
        properties.set("view-distance", 7);
        properties.set("online-mode", !GameOptions.BOTS);

        Files.createDirectories(SERVER);
        properties.saveToFile(PROPERTIES.toString());
        System.out.println("Server properties updated successfully.");
    }

    /** Copies the buildings of the control points to the world, so that structure blocks can load them. */
    public void copyStructures() throws IOException {
        copy(GENERATED_SOURCE, getWorldFolder().resolve("generated"));
    }

    public Path getWorldFolder() {
        return SERVER.resolve(properties.get("level-name"));
    }

    /** @return the folder of the datapack of this session. */
    public Path getDatapackFolder(GameSession session) {
        return getWorldFolder().resolve("datapacks").resolve(DatapackConfig.getFolderName(session.getUhcNumber()));
    }

    /** Copies a file, or a folder with everything in it. Existing files are replaced. */
    static void copy(Path source, Path target) throws IOException {
        try (Stream<Path> paths = Files.walk(source)) {
            paths.forEach(path -> {
                final Path destination = target.resolve(source.relativize(path).toString());
                try {
                    if (Files.isDirectory(path)) {
                        Files.createDirectories(destination);
                    } else {
                        Files.createDirectories(destination.toAbsolutePath().getParent());
                        Files.copy(path, destination, StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }
}
