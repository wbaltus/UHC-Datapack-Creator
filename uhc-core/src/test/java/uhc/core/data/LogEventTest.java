package uhc.core.data;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogEventTest {

    @Test
    void readsWhatItWrites() {
        final LogEvent event = new LogEvent("victory", Map.of("alive", "Snodog627,Em0tic0n1212"));
        assertEquals("event=victory alive=Snodog627,Em0tic0n1212", event.format());
        for (String start : List.of("[17:14:16] [Server thread/INFO]: [UHC] ", "[17:14:16 INFO]: [UHC] ")) {
            final LogEvent read = LogEvent.parse(start + event.format()).orElseThrow();
            assertEquals(event, read);
            assertEquals(List.of("Snodog627", "Em0tic0n1212"), read.list("alive"));
            assertEquals(List.of(), read.list("winner"));
        }
    }

    @Test
    void ignoresTheChatAndOtherLines() {
        assertTrue(LogEvent.parse("[17:14:16] [Async Chat Thread - #0/INFO]: <Vogelfan> [UHC] event=death player=YeetFrog").isEmpty());
        assertTrue(LogEvent.parse("[17:14:16] [Async Chat Thread - #0/INFO]: <Vogelfan> [1]: [UHC] event=death player=YeetFrog").isEmpty());
        assertTrue(LogEvent.parse("[17:14:16] [Server thread/INFO]: [UHC] CONSOLE: /uhc status").isEmpty());
    }

    @Test
    void refusesSpaces() {
        final Map<String, String> values = Map.of("winner", "Dark Red");
        assertThrows(IllegalArgumentException.class, () -> new LogEvent("victory", values));
    }
}
