package uhc.server;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Copies the active plugins to the server.
 */
public final class PluginInstaller {

    private static final Path SOURCE = Path.of("plugins");
    private static final Path TARGET = Path.of("Server", "plugins");

    /** Replaces everything in the plugins folder of the server by the active plugins. */
    public void install(List<Plugin> plugins) throws IOException {
        Files.createDirectories(TARGET);
        clear();
        for (Plugin plugin : plugins) {
            if (!plugin.active()) continue;
            for (String file : plugin.files()) {
                copy(file);
            }
        }
    }

    private void copy(String file) throws IOException {
        final Path source = SOURCE.resolve(file);
        if (Files.notExists(source)) {
            throw new NoSuchFileException(source.toString(), null, "This plugin is listed in Plugin.java, but the file does not exist.");
        }
        try {
            ServerFiles.copy(source, TARGET.resolve(file));
        } catch (FileSystemException e) {
            // A running server locks its plugins. They have not been removed in that case.
            if (Files.notExists(TARGET.resolve(file))) {
                throw e;
            }
            System.out.println("Plugin \"" + file + "\" is in use and has not been replaced.");
        }
    }

    private void clear() throws IOException {
        final List<File> files;
        try (Stream<Path> paths = Files.walk(TARGET)) {
            files = paths.filter(path -> !path.equals(TARGET)).sorted(Comparator.reverseOrder()).map(Path::toFile).toList();
        }
        for (File file : files) {
            if (!file.delete()) {
                System.out.println("Failed to delete file or directory: " + file);
            }
        }
    }
}
