package by.ely.legacy.online;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * AI generated.
 */
class TexturesCacheTest {
    private final AtomicInteger lookups = new AtomicInteger();

    @Test
    void looksUpOncePerPlayer() throws IOException {
        TexturesCache cache = new TexturesCache((username, http) -> {
            lookups.incrementAndGet();
            return Textures.NONE;
        });

        cache.find("Notch", null);
        cache.find("notch", null);
        assertEquals(1, lookups.get());

        cache.find("jeb_", null);
        assertEquals(2, lookups.get());
    }

    @Test
    void retriesFailedLookup() throws IOException {
        TexturesCache cache = new TexturesCache((username, http) -> {
            if (lookups.incrementAndGet() == 1) {
                throw new IOException("the service is down");
            }

            return Textures.NONE;
        });

        assertThrows(IOException.class, () -> cache.find("Notch", null));
        assertSame(Textures.NONE, cache.find("Notch", null));
    }
}
