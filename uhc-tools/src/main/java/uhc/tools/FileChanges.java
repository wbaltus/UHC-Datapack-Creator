package uhc.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** New texts of files. They are saved together, so that a mistake never leaves half of the changes. */
final class FileChanges {

    private final Map<Path, String> contents = new LinkedHashMap<>();

    static String read(Path file) throws IOException {
        return Files.readString(file).replace("\r\n", "\n");
    }

    /** Keeps the line endings of the file, so that git only shows the real changes. */
    void put(Path file, String content) throws IOException {
        final boolean windows = Files.exists(file) && Files.readString(file).contains("\r\n");
        contents.put(file, windows ? content.replace("\n", "\r\n") : content);
    }

    void putAll(Map<Path, String> files) throws IOException {
        for (Map.Entry<Path, String> file : files.entrySet()) put(file.getKey(), file.getValue());
    }

    List<Path> files() {
        return List.copyOf(contents.keySet());
    }

    /** @return the files that are different from what is saved now. */
    List<Path> changedFiles() throws IOException {
        final List<Path> changed = new ArrayList<>();
        for (Map.Entry<Path, String> file : contents.entrySet()) {
            // An empty line at the end makes no difference
            if (!Files.exists(file.getKey())
                    || !read(file.getKey()).stripTrailing().equals(file.getValue().replace("\r\n", "\n").stripTrailing())) {
                changed.add(file.getKey());
            }
        }
        return changed;
    }

    void save() throws IOException {
        for (Path file : changedFiles()) {
            Files.createDirectories(file.getParent());
            Files.writeString(file, contents.get(file));
        }
    }
}
