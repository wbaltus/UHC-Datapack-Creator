package uhc.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** The files with the text of each post on Reddit. The statistics are divided over two posts, because one would be too long. */
public final class RedditFiles {

    /** Reddit refuses a post with more characters. Characters for bold text, such as **, count as well. */
    static final int MAXIMUM_LENGTH = 40_000;

    private final Path folder;

    public RedditFiles(Path community) {
        this.folder = community.resolve("Reddit");
    }

    public StatsPost readStats() throws IOException {
        return new StatsPost(Files.readString(folder.resolve("stats-1.md")), Files.readString(folder.resolve("stats-2.md")));
    }

    /** @return the new text of each file. */
    public Map<Path, String> write(StatsPost stats, StatData data) {
        final Map<Path, String> result = new LinkedHashMap<>();
        result.put(folder.resolve("stats-1.md"), stats.firstPart());
        result.put(folder.resolve("stats-2.md"), stats.secondPart());
        result.put(rankings(), RedditText.post(data));
        return result;
    }

    public Path rankings() {
        return folder.resolve("rankings.md");
    }

    /** @return the length of a post, and a warning if it is too long. */
    static String describeLength(String text) {
        // Reddit counts the end of a line as one character
        final int length = text.replace("\r\n", "\n").length();
        return length + " of " + MAXIMUM_LENGTH + " characters" + (length > MAXIMUM_LENGTH ? ". THIS IS TOO LONG FOR REDDIT" : "");
    }
}
