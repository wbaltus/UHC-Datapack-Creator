package uhc.core.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Something that happened in a match, as a line in the server log: {@code event=death season=62 player=YeetFrog}. The plugin writes
 * these lines, and the tools read them. Names and values cannot contain spaces.
 */
public record LogEvent(String name, Map<String, String> values) {

    /** The plugin name has to follow directly after the time. A player who types an event in the chat is then ignored. */
    private static final Pattern LINE = Pattern.compile("^\\[[^\\]]*\\](?: \\[[^\\]]*\\])?: \\[UHC\\] event=(\\S+)(.*)$");

    public LogEvent {
        values = new LinkedHashMap<>(values);
        values.forEach((key, value) -> {
            if (value.contains(" ")) throw new IllegalArgumentException("\"" + value + "\" contains a space.");
        });
    }

    /** @return the text after the name of the plugin. */
    public String format() {
        return "event=" + name + values.entrySet().stream()
                .map(value -> " " + value.getKey() + "=" + value.getValue()).collect(Collectors.joining());
    }

    /** @return the event in a line of the server log, if it has one. */
    public static Optional<LogEvent> parse(String line) {
        final Matcher matcher = LINE.matcher(line);
        if (!matcher.matches()) return Optional.empty();
        final Map<String, String> values = new LinkedHashMap<>();
        for (String part : matcher.group(2).trim().split(" ")) {
            final int separator = part.indexOf('=');
            if (separator > 0) values.put(part.substring(0, separator), part.substring(separator + 1));
        }
        return Optional.of(new LogEvent(matcher.group(1), values));
    }

    /** @return the value, or an empty text. */
    public String get(String key) {
        return values.getOrDefault(key, "");
    }

    public List<String> list(String key) {
        return get(key).isEmpty() ? List.of() : List.of(get(key).split(","));
    }
}
