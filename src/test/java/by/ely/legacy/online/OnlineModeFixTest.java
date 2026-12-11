package by.ely.legacy.online;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * AI generated.
 */
class OnlineModeFixTest {
    private static final Config MOJANG = Config.parse(null);
    private static final Config ELY = Config.parse("services=elyby");

    @Test
    void redirectsJoinAndCheckWithOriginalQuery() throws IOException {
        String join = "?user=Notch&sessionId=token:abc:def&serverId=-1a2b";
        String check = "?user=Notch&serverId=-1a2b";
        for (String host : new String[] {"www.minecraft.net", "session.minecraft.net"}) {
            assertEquals("https://session.minecraft.net/game/joinserver.jsp" + join,
                    target("http://" + host + "/game/joinserver.jsp" + join, MOJANG));
            assertEquals("https://session.minecraft.net/game/checkserver.jsp" + check,
                    target("http://" + host + "/game/checkserver.jsp" + check, MOJANG));
            assertEquals("https://account.ely.by/api/minecraft/session/legacy/join" + join,
                    target("http://" + host + "/game/joinserver.jsp" + join, ELY));
            assertEquals("https://account.ely.by/api/minecraft/session/legacy/hasJoined" + check,
                    target("http://" + host + "/game/checkserver.jsp" + check, ELY));
        }
    }

    @Test
    void encodesNonAsciiOfOriginalQuery() throws IOException {
        // versions before 1.3 put the username unencoded, newer ones encode it as UTF-8 themselves
        String name = "%D0%92%D0%B0%D1%81%D1%8F";
        String raw = "?user=Вася&sessionId=token:abc:def&serverId=-1a2b";
        String join = "?user=" + name + "&sessionId=token:abc:def&serverId=-1a2b";
        assertEquals("https://account.ely.by/api/minecraft/session/legacy/join" + join,
                target("http://www.minecraft.net/game/joinserver.jsp" + raw, ELY));
        assertEquals("https://account.ely.by/api/minecraft/session/legacy/join" + join,
                target("http://session.minecraft.net/game/joinserver.jsp" + join, ELY));
        assertEquals("https://account.ely.by/api/minecraft/session/legacy/hasJoined?user=" + name + "&serverId=-1a2b",
                target("http://session.minecraft.net/game/checkserver.jsp?user=Вася&serverId=-1a2b", ELY));
    }

    @Test
    void leavesOtherRequestsAlone() throws IOException {
        String[] others = {
                "http://s3.amazonaws.com/MinecraftResources/",
                "http://www.minecraft.net/game/",
                "http://www.minecraft.net/skin/Notch.png",
                "http://session.minecraft.net/game/other.jsp?user=Notch",
                "http://example.com/game/joinserver.jsp?user=Notch",
        };

        for (String other : others) {
            assertNull(target(other, MOJANG), other);
        }
    }

    /**
     * @return the URL the fix opens instead of the given one, <code>null</code> if it leaves the request alone
     */
    private static String target(String url, Config config) throws IOException {
        // opening a connection doesn't connect, so no request leaves the test
        Http http = new Http(new URL("http://localhost/"), null, config);
        URLConnection connection = new OnlineModeFix(config).openConnection(new URL(url), http);
        return connection == null ? null : connection.getURL().toString();
    }
}
