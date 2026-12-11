package by.ely.legacy.online;

import com.grack.nanojson.JsonObject;

final class Textures {
    static final Textures NONE = new Textures(null, false, null);

    private final String skin;
    private final boolean slim;
    private final String cape;

    Textures(String skin, boolean slim, String cape) {
        this.skin = skin;
        this.slim = slim;
        this.cape = cape;
    }

    /**
     * Reads the textures in the format of the <code>textures</code> profile property of Mojang,
     * which the endpoint of {@link TexturesJsonSource} answers too:
     * <code>
     *     {
     *         "SKIN": {
     *             "url": "...",
     *             "metadata": {
     *                 "model": "slim"
     *             }
     *         },
     *         "CAPE": {
     *             "url": "..."
     *         }
     *     }
     * </code>
     */
    static Textures parse(JsonObject json) {
        JsonObject skin = json.getObject("SKIN");
        JsonObject cape = json.getObject("CAPE");
        JsonObject metadata = skin == null ? null : skin.getObject("metadata");

        return new Textures(
            skin == null ? null : skin.getString("url"),
            metadata != null && "slim".equals(metadata.getString("model")),
            cape == null ? null : cape.getString("url")
        );
    }

    /**
     * @return the URL of the skin, <code>null</code> if the player has none
     */
    String getSkin() {
        return skin;
    }

    boolean isSlim() {
        return slim;
    }

    /**
     * @return the URL of the cape, <code>null</code> if the player has none
     */
    String getCape() {
        return cape;
    }
}
