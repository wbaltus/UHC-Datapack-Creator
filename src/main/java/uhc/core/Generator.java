package uhc.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * Writes a datapack to a folder.
 * <p>Only files that changed are written, and files that no longer belong in the datapack are deleted.</p>
 */
public class Generator {

    private static final Logger LOGGER = Logger.getLogger(Generator.class.getName());
    /** The icon of the datapack, in src/main/resources. */
    private static final String ICON = "pack.png";

    /** Files that are made by another part of the program, and may not be deleted. */
    private final Set<Path> keptFiles = new HashSet<>();

    /**
     * Keeps a component that is written separately, like the generated teams.
     *
     * @param namespace the namespace of the component.
     * @param category  the kind of component, for example {@code function}.
     * @param path      the path of the file within the category.
     */
    public Generator keep(String namespace, String category, String path) {
        keptFiles.add(Path.of("data", namespace, category, path));
        return this;
    }

    /**
     * Writes the complete datapack.
     *
     * @param datapack the datapack to write.
     * @param folder   the folder of the datapack itself.
     */
    public void generate(Datapack datapack, Path folder) throws IOException {
        final Map<Path, String> files = collectFiles(datapack);
        files.put(Path.of("pack.mcmeta"), createMetadata());

        Files.createDirectories(folder);
        deleteObsoleteFiles(folder, files.keySet());
        for (Map.Entry<Path, String> file : files.entrySet()) {
            writeIfChanged(folder.resolve(file.getKey()), file.getValue());
        }
        copyIcon(folder.resolve(ICON));
    }

    /** Writes one component without changing the rest of the datapack. */
    public void generateSingle(DatapackComponent component, String namespace, Path folder) throws IOException {
        writeIfChanged(folder.resolve(pathOf(namespace, component)), component.generateContent());
    }

    private static Path pathOf(String namespace, DatapackComponent component) {
        return Path.of("data", namespace, component.getCategory(), component.getPath());
    }

    private Map<Path, String> collectFiles(Datapack datapack) {
        final Map<Path, String> files = new LinkedHashMap<>();
        for (Namespace namespace : datapack.getNamespaces().values()) {
            for (List<DatapackComponent> components : namespace.getComponentsByCategory().values()) {
                for (DatapackComponent component : components) {
                    final Path path = pathOf(namespace.getName(), component);
                    if (files.put(path, component.generateContent()) != null) {
                        throw new IllegalStateException("Generator Error: Two parts of the datapack use the file " + path);
                    }
                }
            }
        }
        return files;
    }

    private String createMetadata() {
        return """
                {
                  "pack": {
                    "description": "%s",
                    "min_format": [%d, %d],
                    "max_format": [%d, %d]
                  }
                }
                """.formatted(DatapackConfig.PACK_DESCRIPTION,
                DatapackConfig.PACK_FORMAT_MAJOR, DatapackConfig.PACK_FORMAT_MINOR,
                DatapackConfig.PACK_FORMAT_MAJOR, DatapackConfig.PACK_FORMAT_MINOR);
    }

    private void deleteObsoleteFiles(Path folder, Set<Path> files) throws IOException {
        final Path data = folder.resolve("data");
        if (!Files.exists(data)) {
            return;
        }
        final List<Path> existing;
        try (Stream<Path> paths = Files.walk(data)) {
            // Files come before the folder that contains them.
            existing = paths.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path path : existing) {
            final Path relative = folder.relativize(path);
            if (Files.isRegularFile(path)) {
                if (!files.contains(relative) && !keptFiles.contains(relative)) {
                    Files.delete(path);
                    LOGGER.info("DELETE: " + relative);
                }
            } else if (isEmpty(path)) {
                Files.delete(path);
            }
        }
    }

    /** Copies the icon, or removes the old one if the program has no icon. */
    private void copyIcon(Path target) throws IOException {
        try (InputStream icon = Generator.class.getClassLoader().getResourceAsStream(ICON)) {
            if (icon == null) {
                LOGGER.warning("There is no " + ICON + " in the resources, so the datapack has no icon.");
                Files.deleteIfExists(target);
                return;
            }
            final byte[] content = icon.readAllBytes();
            if (!Files.exists(target) || !Arrays.equals(Files.readAllBytes(target), content)) {
                Files.write(target, content);
            }
        }
    }

    private boolean isEmpty(Path folder) throws IOException {
        try (Stream<Path> paths = Files.list(folder)) {
            return paths.findAny().isEmpty();
        }
    }

    private void writeIfChanged(Path file, String content) throws IOException {
        if (Files.exists(file) && Files.readString(file, StandardCharsets.UTF_8).equals(content)) {
            LOGGER.fine("UNCHANGED: " + file);
            return;
        }
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
        LOGGER.fine("WRITE: " + file);
    }
}
