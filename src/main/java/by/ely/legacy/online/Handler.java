package by.ely.legacy.online;

import java.io.IOException;
import java.net.Proxy;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;

final class Handler extends URLStreamHandler {
    private final Config config;
    private final URL httpContext;
    private final Fix[] fixes;

    /**
     * @param fixes tried in this order, the first one that handles the request answers it
     */
    Handler(Config config, URL httpContext, Fix[] fixes) {
        this.config = config;
        this.httpContext = httpContext;
        this.fixes = fixes;
    }

    /**
     * @return whether the handler replaces the JDK's handler of the protocol: the one of the context it was given
     */
    boolean handles(String protocol) {
        return protocol.equals(httpContext.getProtocol());
    }

    @Override
    protected URLConnection openConnection(URL address) throws IOException {
        return openConnection(address, null);
    }

    @Override
    protected URLConnection openConnection(URL address, Proxy proxy) throws IOException {
        Http http = new Http(httpContext, proxy, config);
        for (Fix fix : fixes) {
            URLConnection connection = fix.openConnection(address, http);
            if (connection != null) {
                return connection;
            }
        }

        return http.openAsIs(address.toString());
    }

    @Override
    protected int getDefaultPort() {
        // Extended URLStreamHandler by default returns -1, so if we don't manually restore the default port,
        // it would fail any request made by, for example, mod, that doesn't set port explicitly: http://example.com:80/resource.
        return httpContext.getDefaultPort();
    }
}
