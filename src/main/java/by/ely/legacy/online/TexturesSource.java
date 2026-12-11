package by.ely.legacy.online;

import java.io.IOException;

interface TexturesSource {
    /**
     * @param username the player's name as the game requested it
     * @param http     the requests on behalf of the game's request
     * @return the textures of the player
     * @throws IOException if the player is unknown or the service fails
     */
    Textures find(String username, Http http) throws IOException;
}
