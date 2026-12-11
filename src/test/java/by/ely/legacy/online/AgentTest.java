package by.ely.legacy.online;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Starts a JVM with the built jar as its Java agent: the factory can be installed only once per JVM, and the agent
 * must keep the game starting even with broken options.
 * <p>
 * AI generated.
 */
class AgentTest {
    private static final String UUID = "069a79f444e94726a5befca90e38aaf5";
    private static final byte[] SKIN = png(64, 64);
    private static final byte[] CAPE = png(64, 32);

    private final List<String> requests = Collections.synchronizedList(new ArrayList<String>());
    private HttpServer server;
    private String origin;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.start();
        origin = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void redirectsWithQueryAndUserAgent() throws Exception {
        String output = runGame(
                "skins=" + origin + "/skins/{username}.png,capes=" + origin + "/capes/{username}.png,joinserver=" + origin + "/join,"
                        + "minecraftVersion=1.5.2,launcher=Test/1.0",
                "http://skins.minecraft.net/MinecraftSkins/Notch.png",
                "http://skins.minecraft.net/MinecraftCloaks/Notch.png",
                "http://session.minecraft.net/game/joinserver.jsp?user=Notch&sessionId=token:abc:def&serverId=1",
                origin + "/other");

        assertTrue(output.contains("Online fixes are applied"), output);
        // http URLs that aren't redirected must behave as without the agent
        assertTrue(output.contains("probe defaultPort=80"), output);
        assertTrue(output.contains("MinecraftSkins/Notch.png -> 200 image 64x32"), output);
        assertTrue(output.contains("MinecraftCloaks/Notch.png -> 404"), output);
        assertTrue(output.contains("Cannot load the cape of Notch: java.io.IOException: " + origin + "/capes/Notch.png answered 404"), output);
        assertTrue(output.contains("joinserver.jsp?user=Notch&sessionId=token:abc:def&serverId=1 -> 200 OK"), output);
        assertTrue(output.contains("/other -> 200 other"), output);

        // the version comes from the manifest of the agent jar
        String userAgent = "legacy-online-fixes/" + System.getProperty("agentVersion") + " (Test/1.0)";
        String query = "minecraft_version=1.5.2";
        assertEquals(5, requests.size(), requests.toString());
        assertEquals("/skins/Notch.png?" + query + " | " + userAgent, requests.get(0));
        // the JDK follows the redirect from skinsystem to the storage, keeping the User-Agent
        assertEquals("/storage/Notch.png | " + userAgent, requests.get(1));
        assertEquals("/capes/Notch.png?" + query + " | " + userAgent, requests.get(2));
        assertEquals("/join?user=Notch&sessionId=token:abc:def&serverId=1&" + query + " | " + userAgent, requests.get(3));
        // requests that aren't redirected keep the JVM's own User-Agent
        assertTrue(requests.get(4).matches("/other \\| Java/\\S+"), requests.get(4));
    }

    @Test
    void loadsTexturesThroughProfiles() throws Exception {
        String output = runGame("uuids=" + origin + "/uuids/{username},profiles=" + origin + "/profiles/{uuid}",
                "http://skins.minecraft.net/MinecraftSkins/Notch.png",
                "http://skins.minecraft.net/MinecraftCloaks/Notch.png");

        assertTrue(output.contains("MinecraftSkins/Notch.png -> 200 image 64x32"), output);
        assertTrue(output.contains("MinecraftCloaks/Notch.png -> 200 image 64x32"), output);
        // the cape comes from the cached profile
        assertEquals(4, requests.size(), requests.toString());
        assertTrue(requests.get(0).startsWith("/uuids/Notch |"), requests.get(0));
        assertTrue(requests.get(1).startsWith("/profiles/" + UUID + " |"), requests.get(1));
        assertTrue(requests.get(2).startsWith("/storage/slim.png |"), requests.get(2));
        assertTrue(requests.get(3).startsWith("/storage/cape.png |"), requests.get(3));
    }

    @Test
    void loadsTexturesThroughTexturesEndpoint() throws Exception {
        String output = runGame("services=elyby,textures=" + origin + "/textures/{username}",
                "http://skins.minecraft.net/MinecraftSkins/Notch.png",
                "http://skins.minecraft.net/MinecraftCloaks/Notch.png");

        assertTrue(output.contains("MinecraftSkins/Notch.png -> 200 image 64x32"), output);
        assertTrue(output.contains("MinecraftCloaks/Notch.png -> 404"), output);
        assertTrue(output.contains("Notch has no cape"), output);
        assertEquals(2, requests.size(), requests.toString());
        assertTrue(requests.get(0).startsWith("/textures/Notch |"), requests.get(0));
        assertTrue(requests.get(1).startsWith("/storage/classic.png |"), requests.get(1));
    }

    @Test
    void invalidOptionsKeepGameRunning() throws Exception {
        String output = runGame("joins=" + origin + "/join", origin + "/other");

        assertTrue(output.contains("Invalid options, online fixes are disabled: unknown key \"joins\""), output);
        assertTrue(output.contains("/other -> 200 other"), output);
        assertFalse(output.contains("Online fixes are applied"), output);
    }

    private String runGame(String agentArgs, String... urls) throws Exception {
        List<String> command = new ArrayList<>();
        command.add(new File(System.getProperty("java.home"), "bin/java").getPath());
        command.add("-javaagent:" + System.getProperty("agentJar") + "=" + agentArgs);
        command.add("-cp");
        // only the probe: the fixes must come from the agent jar
        command.add(new File(AgentProbe.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath());
        command.add(AgentProbe.class.getName());
        Collections.addAll(command, urls);

        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = read(process.getInputStream());
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), output);
        assertEquals(0, process.exitValue(), output);

        return output;
    }

    private void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getRawPath();
        String query = exchange.getRequestURI().getRawQuery();
        requests.add(path + (query == null ? "" : "?" + query) + " | " + exchange.getRequestHeaders().getFirst("User-Agent"));

        if (path.startsWith("/skins/")) {
            exchange.getResponseHeaders().add("Location", "/storage/" + path.substring("/skins/".length()));
            respond(exchange, 301, new byte[0]);
        } else if (path.startsWith("/storage/")) {
            respond(exchange, 200, path.equals("/storage/cape.png") ? CAPE : SKIN);
        } else if (path.startsWith("/uuids/")) {
            respond(exchange, 200, "{\"id\": \"" + UUID + "\", \"name\": \"Notch\"}");
        } else if (path.equals("/profiles/" + UUID)) {
            String textures = "{\"textures\": {\"SKIN\": {\"url\": \"" + origin + "/storage/slim.png\", \"metadata\": {\"model\": \"slim\"}},"
                    + " \"CAPE\": {\"url\": \"" + origin + "/storage/cape.png\"}}}";
            respond(exchange, 200, "{\"id\": \"" + UUID + "\", \"properties\": [{\"name\": \"textures\", \"value\": \""
                    + Base64.getEncoder().encodeToString(textures.getBytes("UTF-8")) + "\"}]}");
        } else if (path.startsWith("/textures/")) {
            respond(exchange, 200, "{\"SKIN\": {\"url\": \"" + origin + "/storage/classic.png\"}}");
        } else if (path.equals("/join")) {
            respond(exchange, 200, "OK");
        } else if (path.equals("/other")) {
            respond(exchange, 200, "other");
        } else {
            respond(exchange, 404, new byte[0]);
        }
    }

    private static void respond(HttpExchange exchange, int code, String body) throws IOException {
        respond(exchange, code, body.getBytes("UTF-8"));
    }

    private static void respond(HttpExchange exchange, int code, byte[] bytes) throws IOException {
        exchange.sendResponseHeaders(code, bytes.length == 0 ? -1 : bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static byte[] png(int width, int height) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String read(InputStream in) throws IOException {
        try (InputStream input = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }

            return out.toString("UTF-8");
        }
    }
}
