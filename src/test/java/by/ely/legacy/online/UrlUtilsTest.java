package by.ely.legacy.online;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * AI generated.
 */
class UrlUtilsTest {
    @Test
    void appendsQuery() {
        assertEquals("http://example.com/a", UrlUtils.appendQuery("http://example.com/a", ""));
        assertEquals("http://example.com/a?b=c", UrlUtils.appendQuery("http://example.com/a", "b=c"));
        assertEquals("http://example.com/a?x=y&b=c", UrlUtils.appendQuery("http://example.com/a?x=y", "b=c"));
    }
}
