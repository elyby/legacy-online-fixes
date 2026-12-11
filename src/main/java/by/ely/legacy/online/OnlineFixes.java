package by.ely.legacy.online;

import java.net.MalformedURLException;
import java.net.URL;

public final class OnlineFixes {
    private OnlineFixes() {}

    /**
     * An entry point for javaagent run.
     *
     * @param args see Config::parse() for the format description
     */
    public static void premain(String args) {
        try {
            apply(args);
        } catch (Throwable e) {
            Log.error("Cannot apply online fixes", e);
        }
    }

    /**
     * Installs the fixes into the current JVM. A JVM allows to do it only once.
     *
     * @param args the options in the Java agent argument format, may be <code>null</code>
     * @return <code>true</code> if the fixes have been installed
     */
    public static boolean apply(String args) {
        Config config;
        try {
            config = Config.parse(args);
        } catch (IllegalArgumentException e) {
            // Any fallback would send user's token to a service nobody chose, so abort
            Log.error("Invalid options, online fixes are disabled: " + e.getMessage());
            return false;
        }

        Handler handler = new Handler(config, httpContext(), new Fix[] {
            new TexturesFix(new TexturesCache(config.getTextures())),
            new OnlineModeFix(config),
        });

        try {
            // null for the other protocols keeps the JDK's own handlers for them
            URL.setURLStreamHandlerFactory(protocol -> handler.handles(protocol) ? handler : null);
        } catch (Error e) {
            // the JDK takes one factory per JVM, so another agent or mod has installed its own
            Log.error("Online fixes are disabled: the JVM already has a URLStreamHandlerFactory");
            return false;
        }

        Log.info("Online fixes are applied: " + config);

        return true;
    }

    /**
     * Must be created before the factory is installed: a URL built on this context keeps the JDK's original http
     * handler, so the requests of the fixes bypass {@link Handler}. The handler of each protocol is separate, and only
     * http matters, because the targeted Minecraft versions query the endpoints only via http.
     */
    private static URL httpContext() {
        try {
            return new URL("http", "localhost", "/");
        } catch (MalformedURLException e) {
            // thrown only for a protocol the JVM has no handler for
            throw new IllegalStateException("the JVM has no http handler", e);
        }
    }
}
