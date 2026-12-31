package uhc.server;

import java.io.IOException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Copies the active plugins to the server, and keeps the data that plugins saved there.
 */
public final class PluginInstaller {

    private static final Path SOURCE = Path.of("plugins");
    private static final Path TARGET = Path.of("Server", "plugins");
    private static final String PLUGIN_EXTENSION = ".jar";
    /** The version in a file name like {@code ViaVersion-5.7.1.jar}, with everything behind it. */
    private static final Pattern VERSION = Pattern.compile("-\\d.*");

    /**
     * Installs the active plugins with their settings, and removes the ones that are turned off or have another version.
     * All other files in the plugins folder of the server stay there.
     */
    public void install(List<Plugin> plugins) throws IOException {
        Files.createDirectories(TARGET);
        removeOldPlugins(plugins);
        for (Plugin plugin : plugins) {
            if (!plugin.active()) continue;
            for (String file : plugin.files()) {
                copy(file);
            }
        }
    }

    private void copy(String name) throws IOException {
        final Path source = SOURCE.resolve(name);
        if (Files.notExists(source)) {
            throw new NoSuchFileException(source.toString(), null, "This plugin is listed in Plugin.java, but the file does not exist.");
        }
        final List<Path> files;
        try (Stream<Path> paths = Files.walk(source)) {
            files = paths.filter(Files::isRegularFile).toList();
        }
        for (Path file : files) {
            copyIfChanged(file, TARGET.resolve(SOURCE.relativize(file)));
        }
    }

    private void copyIfChanged(Path source, Path target) throws IOException {
        try {
            if (Files.exists(target) && Files.mismatch(source, target) == -1) {
                return;
            }
            Files.createDirectories(target.getParent());
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (FileSystemException e) {
            // A running server locks its plugins.
            if (Files.notExists(target)) {
                throw e;
            }
            System.out.println("Plugin \"" + TARGET.relativize(target) + "\" is in use and has not been replaced.");
        }
    }

    /** Two versions of the same plugin would both be loaded, so only the active version may stay. */
    private void removeOldPlugins(List<Plugin> plugins) throws IOException {
        final Set<String> active = new HashSet<>();
        final Set<String> known = new HashSet<>();
        for (Plugin plugin : plugins) {
            for (String file : plugin.files()) {
                if (!file.endsWith(PLUGIN_EXTENSION)) continue;
                known.add(withoutVersion(file));
                if (plugin.active()) active.add(file);
            }
        }
        final List<Path> installed;
        try (Stream<Path> paths = Files.list(TARGET)) {
            installed = paths.filter(path -> path.toString().endsWith(PLUGIN_EXTENSION) && Files.isRegularFile(path)).toList();
        }
        for (Path file : installed) {
            final String name = file.getFileName().toString();
            if (active.contains(name) || !known.contains(withoutVersion(name))) continue;
            try {
                Files.delete(file);
            } catch (FileSystemException e) {
                System.out.println("Plugin \"" + name + "\" is in use and has not been removed. Stop the server and run the program again.");
            }
        }
    }

    /** @return the name of the plugin, for example {@code ViaVersion}. */
    private static String withoutVersion(String file) {
        return VERSION.matcher(file).replaceFirst("").replace(PLUGIN_EXTENSION, "");
    }
}
