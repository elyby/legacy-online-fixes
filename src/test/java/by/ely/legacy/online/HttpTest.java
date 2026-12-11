package by.ely.legacy.online;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.net.ssl.HttpsURLConnection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI generated.
 */
class HttpTest {
    @Test
    void addsQueryAndUserAgentOfFixes() throws Exception {
        URL context = new URL("http://localhost/");
        HttpURLConnection connection = new Http(context, null, Config.parse(null)).open("http://example.com/a?b=1");
        assertEquals("http://example.com/a?b=1", connection.getURL().toString());
        String userAgent = connection.getRequestProperty("User-Agent");
        assertTrue(userAgent.matches("legacy-online-fixes/\\S+"), userAgent);

        Config config = Config.parse("minecraftVersion=1.5.2 beta,launcher=My Launcher/1.0");
        connection = new Http(context, null, config).open("http://example.com/a?b=1");
        assertEquals("http://example.com/a?b=1&minecraft_version=1.5.2+beta", connection.getURL().toString());
        userAgent = connection.getRequestProperty("User-Agent");
        assertTrue(userAgent.matches("legacy-online-fixes/\\S+ \\(My Launcher/1\\.0\\)"), userAgent);
    }

    @Test
    void bundlesIsrgRoots() throws Exception {
        List<String> subjects = new ArrayList<>();
        try (InputStream pem = Http.class.getResourceAsStream("isrg-roots.pem")) {
            for (Certificate certificate : CertificateFactory.getInstance("X.509").generateCertificates(pem)) {
                subjects.add(((X509Certificate) certificate).getSubjectX500Principal().getName());
            }
        }

        assertEquals(Arrays.asList(
                "CN=ISRG Root X1,O=Internet Security Research Group,C=US",
                "CN=ISRG Root X2,O=Internet Security Research Group,C=US"), subjects);
    }

    @Test
    void httpsConnectionsTrustBundledRoots() throws Exception {
        Http http = new Http(new URL("http://localhost/"), null, Config.parse(null));
        HttpsURLConnection connection = (HttpsURLConnection) http.openAsIs("https://example.com/");
        // on any error the bundled roots are dropped silently, keeping only the JVM defaults
        assertNotSame(HttpsURLConnection.getDefaultSSLSocketFactory(), connection.getSSLSocketFactory());
    }
}
