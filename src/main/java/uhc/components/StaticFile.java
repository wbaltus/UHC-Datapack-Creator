package uhc.components;

import uhc.core.DatapackComponent;
import uhc.core.Namespace;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * A file that is not generated, but copied from the project into the datapack.
 */
public record StaticFile(String category, String path, String content) implements DatapackComponent {

    /**
     * Adds all files in a folder to a namespace.
     *
     * @param namespace the namespace that gets the files.
     * @param folder    the folder in the project, which is also the name of the folder in the namespace.
     */
    public static void addFolder(Namespace namespace, String folder) throws IOException {
        final Path root = Path.of(folder);
        final List<Path> files;
        try (Stream<Path> paths = Files.walk(root)) {
            files = paths.filter(Files::isRegularFile).sorted().toList();
        }
        for (Path file : files) {
            final String path = root.relativize(file).toString().replace('\\', '/');
            namespace.addComponent(new StaticFile(folder, path, Files.readString(file, StandardCharsets.UTF_8)));
        }
    }

    @Override public String getCategory() { return category; }
    @Override public String getPath() { return path; }
    @Override public String generateContent() { return content; }
}
