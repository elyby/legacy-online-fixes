package by.ely.legacy.online;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI generated.
 */
class HandlerTest {
    private final List<String> asked = new ArrayList<>();
    private final URL address;

    HandlerTest() throws IOException {
        address = new URL("http://example.com/resource?a=1");
    }

    @Test
    void firstFixThatHandlesRequestAnswers() throws IOException {
        URLConnection answer = LocalResponse.notFound(address);
        Fix third = fix("third", LocalResponse.ok(address, null));
        Handler handler = handler(fix("first", null), fix("second", answer), third);

        assertSame(answer, handler.openConnection(address));
        assertEquals(Arrays.asList("first", "second"), asked);
    }

    @Test
    void opensRequestAsIsWhenNoFixHandlesIt() throws IOException {
        // opening a connection doesn't connect, so no request leaves the test
        URLConnection connection = handler(fix("first", null), fix("second", null)).openConnection(address);

        assertEquals(address, connection.getURL());
        assertFalse(connection instanceof LocalResponse);
        assertEquals(Arrays.asList("first", "second"), asked);
    }

    @Test
    void passesFailureOfFixToGame() throws IOException {
        Fix failing = (address, http) -> {
            asked.add("failing");
            throw new IOException("the join has failed");
        };

        assertThrows(IOException.class, () -> handler(failing, fix("next", null)).openConnection(address));
        assertEquals(Collections.singletonList("failing"), asked);
    }

    @Test
    void replacesProtocolOfContext() throws IOException {
        Handler handler = handler();

        assertTrue(handler.handles("http"));
        assertFalse(handler.handles("https"));
        assertEquals(80, handler.getDefaultPort());
    }

    private Handler handler(Fix... fixes) throws IOException {
        return new Handler(Config.parse(null), new URL("http://localhost/"), fixes);
    }

    private Fix fix(String name, URLConnection answer) {
        return (address, http) -> {
            asked.add(name);
            return answer;
        };
    }
}
