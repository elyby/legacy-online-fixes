package by.ely.legacy.online;

final class SkinAndCapeSource implements TexturesSource {
    private final String skinsUrlTemplate;
    private final String capesUrlTemplate;

    SkinAndCapeSource(String skinsUrlTemplate, String capesUrlTemplate) {
        this.skinsUrlTemplate = skinsUrlTemplate;
        this.capesUrlTemplate = capesUrlTemplate;
    }

    @Override
    public Textures find(String username, Http http) {
        return new Textures(
            UrlUtils.replacePlaceholder(skinsUrlTemplate, Config.USERNAME_PLACEHOLDER, username),
            false, // the URLs tell nothing about the skin model, so every skin is classic
            UrlUtils.replacePlaceholder(capesUrlTemplate, Config.USERNAME_PLACEHOLDER, username)
        );
    }

    @Override
    public String toString() {
        return "skins=" + skinsUrlTemplate + ", capes=" + capesUrlTemplate;
    }
}
