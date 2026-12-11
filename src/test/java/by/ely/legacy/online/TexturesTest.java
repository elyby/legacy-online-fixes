package by.ely.legacy.online;

import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI generated.
 */
class TexturesTest {
    @Test
    void readsSlimSkinAndCape() throws JsonParserException {
        Textures textures = parse("{\"SKIN\": {\"url\": \"http://example.com/s\", \"metadata\": {\"model\": \"slim\"}},"
                + " \"CAPE\": {\"url\": \"http://example.com/c\"}}");
        assertEquals("http://example.com/s", textures.getSkin());
        assertTrue(textures.isSlim());
        assertEquals("http://example.com/c", textures.getCape());
    }

    @Test
    void classicWithoutMetadata() throws JsonParserException {
        Textures textures = parse("{\"SKIN\": {\"url\": \"http://example.com/s\"}}");
        assertEquals("http://example.com/s", textures.getSkin());
        assertFalse(textures.isSlim());
        assertNull(textures.getCape());
    }

    @Test
    void ignoresUnexpectedTypes() throws JsonParserException {
        Textures textures = parse("{\"SKIN\": \"http://example.com/s\", \"CAPE\": {\"url\": 1}}");
        assertNull(textures.getSkin());
        assertNull(textures.getCape());
    }

    private static Textures parse(String json) throws JsonParserException {
        return Textures.parse(JsonParser.object().from(json));
    }
}
