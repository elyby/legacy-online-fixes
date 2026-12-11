package by.ely.legacy.online;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import javax.imageio.ImageIO;

/**
 * Runs in the JVM started by {@link AgentTest}: prints the default port of http URLs, then requests every URL from
 * the arguments, alternating both <code>openConnection</code> overloads, and prints the results, images as their size.
 * <p>
 * AI generated.
 */
public final class AgentProbe {
    public static void main(String[] args) throws IOException {
        System.out.println("probe defaultPort=" + new URL("http://example.com/").getDefaultPort());
        for (int i = 0; i < args.length; i++) {
            try {
                URL url = new URL(args[i]);
                HttpURLConnection connection = (HttpURLConnection) (i % 2 == 0 ? url.openConnection() : url.openConnection(Proxy.NO_PROXY));
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                int code = connection.getResponseCode();
                InputStream in = code < 400 ? connection.getInputStream() : connection.getErrorStream();
                System.out.println("probe " + args[i] + " -> " + code + " " + (in == null ? "" : describe(read(in))));
            } catch (IOException e) {
                System.out.println("probe " + args[i] + " -> " + e.getClass().getSimpleName());
            }
        }
    }

    private static String describe(byte[] body) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(body));
        return image == null ? new String(body, "UTF-8") : "image " + image.getWidth() + "x" + image.getHeight();
    }

    private static byte[] read(InputStream in) throws IOException {
        try (InputStream input = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }

            return out.toByteArray();
        }
    }
}
