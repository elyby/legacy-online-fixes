package by.ely.legacy.online;

import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.net.URLConnection;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * Opens the connections bypassing {@link Handler}, so the requests of the agent don't loop back into it.
 * Adds trust to the ISRG Root X1 certificate, used by Let'sEncrypt.
 */
final class Http {
    private static final String NAME = "legacy-online-fixes";
    private static final int TIMEOUT = 10000;
    // Java 8 before 8u141 doesn't trust ISRG Root X1 of Let'sEncrypt, so the connections opened by the fixes also
    // trust the bundled ISRG roots. The JVM-wide defaults stay untouched.
    private static final SSLSocketFactory SOCKET_FACTORY = createSocketFactory();

    private final URL httpContext;
    private final Proxy proxy;
    private final Config config;

    Http(URL httpContext, Proxy proxy, Config config) {
        this.httpContext = httpContext;
        this.proxy = proxy;
        this.config = config;
    }

    /**
     * Opens a connection with the User-Agent and the query parameters of the fixes.
     */
    HttpURLConnection open(String url) throws IOException {
        String minecraftVersion = config.getMinecraftVersion();
        if (!minecraftVersion.isEmpty()) {
            url = UrlUtils.appendQuery(url, "minecraft_version=" + UrlUtils.encode(minecraftVersion));
        }

        Package pkg = Http.class.getPackage();
        String version = pkg == null ? null : pkg.getImplementationVersion();
        String userAgent = NAME + '/' + (version == null ? "dev" : version);
        String launcher = config.getLauncher();
        if (!launcher.isEmpty()) {
            userAgent += " (" + launcher + ')';
        }

        HttpURLConnection connection = (HttpURLConnection) connect(url);
        connection.setRequestProperty("User-Agent", userAgent);

        return connection;
    }

    /**
     * The game's own request, without the User-Agent and query of the fixes.
     */
    URLConnection openAsIs(String url) throws IOException {
        return connect(url);
    }

    /**
     * Downloads the URL, following the redirects as the JDK does: only within the same protocol.
     *
     * @return the body of the response
     * @throws IOException if the response isn't 200
     */
    byte[] get(String url) throws IOException {
        HttpURLConnection connection = open(url);
        connection.setConnectTimeout(TIMEOUT);
        connection.setReadTimeout(TIMEOUT);
        int code = connection.getResponseCode();
        if (code != HttpURLConnection.HTTP_OK) {
            throw new IOException(url + " answered " + code);
        }

        try (InputStream in = connection.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }

            return out.toByteArray();
        }
    }

    JsonObject json(String url) throws IOException {
        try {
            return JsonParser.object().from(new ByteArrayInputStream(get(url)));
        } catch (JsonParserException e) {
            throw new IOException(url + " answered with invalid JSON: " + e.getMessage(), e);
        }
    }

    /**
     * An http URL built against <code>httpContext</code> inherits its handler,
     * so the context must be created before {@link OnlineFixes} is installed
     * to keep the JDK's own handler
     */
    private URLConnection connect(String spec) throws IOException {
        URL url = new URL(httpContext, spec);
        URLConnection connection = proxy == null ? url.openConnection() : url.openConnection(proxy);
        if (connection instanceof HttpsURLConnection) {
            ((HttpsURLConnection) connection).setSSLSocketFactory(SOCKET_FACTORY);
        }

        return connection;
    }

    private static SSLSocketFactory createSocketFactory() {
        try {
            KeyStore trusted = KeyStore.getInstance(KeyStore.getDefaultType());
            trusted.load(null, null);
            int i = 0;
            for (X509Certificate ca : defaultTrustManager().getAcceptedIssuers()) {
                trusted.setCertificateEntry("jvm-" + i++, ca);
            }

            try (InputStream pem = Http.class.getResourceAsStream("isrg-roots.pem")) {
                for (Certificate ca : CertificateFactory.getInstance("X.509").generateCertificates(pem)) {
                    trusted.setCertificateEntry("isrg-" + i++, ca);
                }
            }

            TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            factory.init(trusted);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, factory.getTrustManagers(), null);

            return context.getSocketFactory();
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            // the fixes still work with the JVM defaults, as long as the JVM trusts the services
            Log.error("Cannot load the bundled ISRG roots, using the JVM defaults", e);
            return HttpsURLConnection.getDefaultSSLSocketFactory();
        }
    }

    private static X509TrustManager defaultTrustManager() throws GeneralSecurityException {
        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init((KeyStore) null);
        for (TrustManager manager : factory.getTrustManagers()) {
            if (manager instanceof X509TrustManager) {
                return (X509TrustManager) manager;
            }
        }

        throw new GeneralSecurityException("The JVM has no X509TrustManager");
    }
}
