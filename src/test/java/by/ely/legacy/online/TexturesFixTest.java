package by.ely.legacy.online;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI generated.
 */
class TexturesFixTest {
    @Test
    void answersTexturesOfAllGenerations() throws IOException {
        // classic - beta 1.0, beta 1.7.3 - 1.2.5, 1.3.2 - 1.7.5
        String[] urls = {
                "http://www.minecraft.net/skin/Notch.png",
                "http://s3.amazonaws.com/MinecraftSkins/Notch.png",
                "http://skins.minecraft.net/MinecraftSkins/Notch.png",
                "http://www.minecraft.net/cloak/get.jsp?user=Notch",
                "http://s3.amazonaws.com/MinecraftCloaks/Notch.png",
                "http://skins.minecraft.net/MinecraftCloaks/Notch.png",
        };

        for (String url : urls) {
            assertEquals("Notch", lookedUp(url), url);
        }
    }

    @Test
    void passesNameAsTheGameSentIt() throws IOException {
        // the sources encode the name themselves
        assertEquals("../api/x", lookedUp("http://skins.minecraft.net/MinecraftSkins/../api/x.png"));
        assertEquals("a@example.com", lookedUp("http://skins.minecraft.net/MinecraftSkins/a@example.com.png"));
        assertEquals("a&b=c", lookedUp("http://www.minecraft.net/cloak/get.jsp?user=a&b=c"));
        assertEquals("a.png", lookedUp("http://skins.minecraft.net/MinecraftSkins/a.png.png"));
    }

    @Test
    void leavesOtherRequestsAlone() throws IOException {
        String[] others = {
                "http://s3.amazonaws.com/MinecraftResources/",
                "http://www.minecraft.net/game/",
                "http://www.minecraft.net/game/joinserver.jsp?user=Notch",
                "http://example.com/MinecraftSkins/Notch.png",
        };

        for (String other : others) {
            assertNull(lookedUp(other), other);
        }
    }

    @Test
    void answersNotFoundWhenServiceFails() throws IOException {
        TexturesFix fix = new TexturesFix(new TexturesCache((username, http) -> {
            throw new IOException("the service is down");
        }));

        URLConnection connection = fix.openConnection(new URL("http://www.minecraft.net/skin/Notch.png"), null);
        assertEquals(HttpURLConnection.HTTP_NOT_FOUND, ((HttpURLConnection) connection).getResponseCode());
    }

    /**
     * @return the name the fix looked up for the URL, <code>null</code> if it left the request alone
     */
    private static String lookedUp(String url) throws IOException {
        List<String> names = new ArrayList<>();
        TexturesFix fix = new TexturesFix(new TexturesCache((username, http) -> {
            names.add(username);
            return Textures.NONE;
        }));

        URLConnection connection = fix.openConnection(new URL(url), null);
        if (connection == null) {
            assertTrue(names.isEmpty(), url);
            return null;
        }

        // the player has no textures
        assertEquals(HttpURLConnection.HTTP_NOT_FOUND, ((HttpURLConnection) connection).getResponseCode(), url);
        assertEquals(1, names.size(), url);
        return names.get(0);
    }
}
