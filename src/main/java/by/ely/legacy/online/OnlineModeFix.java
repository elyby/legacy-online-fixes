package by.ely.legacy.online;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;

final class OnlineModeFix implements Fix {
    private final Config config;

    OnlineModeFix(Config config) {
        this.config = config;
    }

    /**
     * Sends the legacy join and check requests to the configured session service.
     * A failed connection throws, so the game sees a failed join.
     */
    @Override
    public URLConnection openConnection(URL address, Http http) throws IOException {
        String target = redirect(address, config);
        if (target == null) {
            return null;
        }

        return http.open(target);
    }

    private static String redirect(URL address, Config config) {
        // Older versions use www.minecraft.net, newer ones session.minecraft.net
        if (!address.getHost().equals("www.minecraft.net") && !address.getHost().equals("session.minecraft.net")) {
            return null;
        }

        String target;
        if (address.getPath().equals("/game/joinserver.jsp")) {
            target = config.getJoinServer();
        } else if (address.getPath().equals("/game/checkserver.jsp")) {
            target = config.getCheckServer();
        } else {
            return null;
        }

        if (address.getQuery() == null) {
            return target;
        }

        return UrlUtils.appendQuery(target, encodeNonAscii(address.getQuery()));
    }

    /**
     * Encodes the non-ASCII characters of the game's query as UTF-8 and leaves the rest as is.
     * <p>
     * Clients before 1.3.0 put the username into the join query unencoded, and the JDK doesn't encode
     * the request line either: it writes the line in the <code>file.encoding</code> of the game's JVM.
     * So a non-Latin username would reach the service as UTF-8 on a UTF-8 system, as Cp1251 on a Russian Windows
     * or as <code>?</code> where the charset lacks its letters.
     * <p>
     * Clients since 1.3.0 and servers since at least 1.2.5 encode every value as UTF-8 themselves,
     * so we must support both behaviors and prevent double-encoding by manually encoding only
     * the non-ASCII characters.
     */
    private static String encodeNonAscii(String query) {
        StringBuilder encoded = new StringBuilder();
        for (byte b : query.getBytes(StandardCharsets.UTF_8)) {
            if (b >= 0) {
                encoded.append((char) b);
            } else {
                encoded.append(String.format("%%%02X", b & 0xFF));
            }
        }

        return encoded.toString();
    }
}
