package uhc.tools;

import uhc.core.data.CommunityFiles;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Finds the current name of players who changed their name, so that results with an old name can be read. */
public final class PreviousNames {

    public static final PreviousNames NONE = new PreviousNames(Map.of());

    private static final String WOLF = " wolf";

    private final Map<String, String> current;

    private PreviousNames(Map<String, String> current) {
        this.current = current;
    }

    /** @param data has the current names, also of players who are not in players.txt anymore. */
    public static PreviousNames read(CommunityFiles files, StatData data) throws IOException {
        final List<String> names = data.players.stream().map(player -> player.name).toList();
        final Map<String, String> current = new HashMap<>();
        for (Map.Entry<String, Integer> previous : files.readPreviousNames().entrySet()) {
            final int id = previous.getValue();
            if (id < 1 || id > names.size()) throw new IOException("previousNames.txt has the unknown identifier " + id + ".");
            if (names.contains(previous.getKey())) {
                throw new IOException(previous.getKey() + " in previousNames.txt is the current name of a player.");
            }
            current.put(previous.getKey(), names.get(id - 1));
        }
        return new PreviousNames(current);
    }

    public String toCurrent(String name) {
        return current.getOrDefault(name, name);
    }

    public List<String> toCurrent(List<String> names) {
        return names.stream().map(this::toCurrent).toList();
    }

    /** Like {@link #toCurrent(String)}, but also for the wolf of a player. */
    public String causeToCurrent(String cause) {
        for (Map.Entry<String, String> name : current.entrySet()) {
            if (cause.toLowerCase(Locale.ROOT).equals((SeasonReport.possessive(name.getKey()) + WOLF).toLowerCase(Locale.ROOT))) {
                return SeasonReport.possessive(name.getValue()) + cause.substring(cause.length() - WOLF.length());
            }
        }
        return toCurrent(cause);
    }
}
