package by.ely.legacy.online;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;

interface Fix {
    /**
     * @param address the game's request
     * @return the response to the request, <code>null</code> if the fix doesn't handle it
     */
    URLConnection openConnection(URL address, Http http) throws IOException;
}
