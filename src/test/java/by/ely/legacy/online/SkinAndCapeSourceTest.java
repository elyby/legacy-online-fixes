package by.ely.legacy.online;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * AI generated.
 */
class SkinAndCapeSourceTest {
    private final SkinAndCapeSource source = new SkinAndCapeSource(
            "http://example.com/s/{username}.png", "http://example.com/c/{username}.png");

    @Test
    void encodesUsername() {
        assertEquals("http://example.com/s/..%2Fapi%2Fx.png", source.find("../api/x", null).getSkin());
        assertEquals("http://example.com/s/a%40example.com.png", source.find("a@example.com", null).getSkin());
        assertEquals("http://example.com/c/a%26b%3Dc.png", source.find("a&b=c", null).getCape());
        assertEquals("http://example.com/s/a.png.png", source.find("a.png", null).getSkin());
        assertEquals("http://example.com/s/%D0%92%D0%B0%D1%81%D1%8F.png", source.find("Вася", null).getSkin());
    }
}
