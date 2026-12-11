package by.ely.legacy.online;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

final class UrlUtils {
    /**
     * @param query the param must be already url encoded
     */
    static String appendQuery(String url, String query) {
        if (query.isEmpty()) {
            return url;
        }

        return url + (url.indexOf('?') == -1 ? '?' : '&') + query;
    }

    static String replacePlaceholder(String template, String placeholder, String value) {
        return template.replace(placeholder, encode(value));
    }

    static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError("UTF-8 should be supported", e);
        }
    }
}
