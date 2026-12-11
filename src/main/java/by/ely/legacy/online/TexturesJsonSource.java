package by.ely.legacy.online;

import java.io.IOException;

final class TexturesJsonSource implements TexturesSource {
    private final String textures;

    TexturesJsonSource(String texturesUrlPlaceholder) {
        this.textures = texturesUrlPlaceholder;
    }

    @Override
    public Textures find(String username, Http http) throws IOException {
        return Textures.parse(http.json(UrlUtils.replacePlaceholder(textures, Config.USERNAME_PLACEHOLDER, username)));
    }

    @Override
    public String toString() {
        return "textures=" + textures;
    }
}
