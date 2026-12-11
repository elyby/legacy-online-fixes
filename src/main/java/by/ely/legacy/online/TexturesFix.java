package by.ely.legacy.online;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;

final class TexturesFix implements Fix {
    // the texture addresses of the old clients without the scheme, the player's name follows them
    private static final String[] SKIN_URLS = {
        "www.minecraft.net/skin/",
        "s3.amazonaws.com/MinecraftSkins/",
        "skins.minecraft.net/MinecraftSkins/",
    };
    private static final String[] CAPE_URLS = {
        "www.minecraft.net/cloak/get.jsp?user=",
        "s3.amazonaws.com/MinecraftCloaks/",
        "skins.minecraft.net/MinecraftCloaks/",
    };
    private static final String PNG = ".png";

    private final TexturesCache cache;

    TexturesFix(TexturesCache cache) {
        this.cache = cache;
    }

    /**
     * Answers the skin and cape requests of the game.
     * Never throws: a texture that can't be loaded is answered with 404.
     */
    @Override
    public URLConnection openConnection(URL address, Http http) {
        String username = nameAfter(address, SKIN_URLS);
        boolean isSkin = username != null;
        if (!isSkin) {
            username = nameAfter(address, CAPE_URLS);
        }

        if (username == null) {
            return null;
        }

        String texture = isSkin ? "skin" : "cape";
        try {
            Textures textures = cache.find(username, http);
            String url = isSkin ? textures.getSkin() : textures.getCape();
            if (url == null) {
                Log.info(username + " has no " + texture);
                return LocalResponse.notFound(address);
            }

            byte[] image = http.get(url);
            return LocalResponse.ok(address, isSkin ? LegacySkin.convert(image, textures.isSlim()) : image);
        } catch (IOException | RuntimeException e) {
            // The game shows the default texture for 404 silently, so the reason goes to our log
            Log.error("Cannot load the " + texture + " of " + username + ": " + e);

            return LocalResponse.notFound(address);
        }
    }

    /**
     * @return the rest of the address after the first matching prefix, without ".png",
     *         <code>null</code> if no prefix matches
     */
    private static String nameAfter(URL address, String[] prefixes) {
        String hostAndFile = address.getHost() + address.getFile();
        for (String prefix : prefixes) {
            if (hostAndFile.startsWith(prefix)) {
                String name = hostAndFile.substring(prefix.length());
                return name.endsWith(PNG) ? name.substring(0, name.length() - PNG.length()) : name;
            }
        }

        return null;
    }
}
