package by.ely.legacy.online;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * A response the fixes make themselves. The old clients cast the connection to <code>HttpURLConnection</code>
 * and check the response code, so it must be extended from it.
 */
final class LocalResponse extends HttpURLConnection {
    private final byte[] body;

    private LocalResponse(URL url, int code, String message, byte[] body) {
        super(url);
        this.responseCode = code;
        this.responseMessage = message;
        this.body = body;
    }

    static LocalResponse ok(URL url, byte[] body) {
        return new LocalResponse(url, HTTP_OK, "OK", body);
    }

    static LocalResponse notFound(URL url) {
        return new LocalResponse(url, HTTP_NOT_FOUND, "Not Found", null);
    }

    @Override
    public void connect() {}

    @Override
    public void disconnect() {}

    @Override
    public boolean usingProxy() {
        return false;
    }

    @Override
    public InputStream getInputStream() throws FileNotFoundException {
        if (body == null) {
            // as the JDK's own connection does for 404
            throw new FileNotFoundException(url.toString());
        }

        return new ByteArrayInputStream(body);
    }
}
