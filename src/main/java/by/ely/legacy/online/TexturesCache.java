package by.ely.legacy.online;

import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Keeps the found textures for a while and deduplicates the concurrent lookups:
 * {@link ProfilesSource} and {@link TexturesJsonSource} provide the skin and the cape in one lookup,
 * while the game requests them separately and often at once, so the second request waits
 * for the lookup of the first one instead of repeating it
 */
final class TexturesCache {
    // the game requests the skin and the cape separately, often at once, and the services limit the request rate
    private static final long TTL = TimeUnit.MINUTES.toMillis(5);

    private final TexturesSource source;
    // shortcut: expired entries are replaced, never removed, fine for the players a game session meets
    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();

    TexturesCache(TexturesSource source) {
        this.source = source;
    }

    Textures find(String username, Http http) throws IOException {
        // the names are case-insensitive for Mojang and Ely.by
        Entry entry = entries.compute(username.toLowerCase(Locale.ROOT),
                (key, old) -> old == null || old.isExpired() ? new Entry() : old);

        return entry.get(username, http);
    }

    private final class Entry {
        private final long created = System.currentTimeMillis();
        private Textures textures;

        // the requests for one player wait for a single lookup; a failed one isn't kept, so the next request retries
        synchronized Textures get(String username, Http http) throws IOException {
            if (textures == null) {
                textures = source.find(username, http);
            }

            return textures;
        }

        boolean isExpired() {
            return System.currentTimeMillis() - created > TTL;
        }
    }
}
