package by.ely.legacy.online;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

final class ProfilesSource implements TexturesSource {
    private final String uuidsUrlTemplate;
    private final String profilesUrlTemplate;

    ProfilesSource(String uuidsUrlTemplate, String profilesUrlTemplate) {
        this.uuidsUrlTemplate = uuidsUrlTemplate;
        this.profilesUrlTemplate = profilesUrlTemplate;
    }

    @Override
    public Textures find(String username, Http http) throws IOException {
        String lookup = UrlUtils.replacePlaceholder(uuidsUrlTemplate, Config.USERNAME_PLACEHOLDER, username);
        String uuid = http.json(lookup).getString("id");
        if (uuid == null) {
            throw new IOException(lookup + " answered without \"id\"");
        }

        JsonArray properties = http.json(UrlUtils.replacePlaceholder(profilesUrlTemplate, Config.UUID_PLACEHOLDER, uuid)).getArray("properties");
        if (properties == null) {
            return Textures.NONE;
        }

        for (int i = 0; i < properties.size(); i++) {
            JsonObject property = properties.getObject(i);
            if (property != null && "textures".equals(property.getString("name"))) {
                return decode(property.getString("value"));
            }
        }

        return Textures.NONE;
    }

    @Override
    public String toString() {
        return "uuids=" + uuidsUrlTemplate + ", profiles=" + profilesUrlTemplate;
    }

    private static Textures decode(String property) throws IOException {
        try {
            String json = new String(Base64.getDecoder().decode(property), StandardCharsets.UTF_8);
            JsonObject textures = JsonParser.object().from(json).getObject("textures");

            return textures == null ? Textures.NONE : Textures.parse(textures);
        } catch (IllegalArgumentException | JsonParserException e) {
            throw new IOException("invalid textures property: " + e.getMessage(), e);
        }
    }
}
