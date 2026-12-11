package by.ely.legacy.online;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Config {
    static final String USERNAME_PLACEHOLDER = "{username}";
    static final String UUID_PLACEHOLDER = "{uuid}";

    private static final String DEFAULT_SERVICES = "mojang";
    // a services value is a set of preset options, the user's options go over it
    private static final Map<String, String> SERVICES = new HashMap<>();

    static {
        SERVICES.put("mojang", "uuids=https://api.minecraftservices.com/minecraft/profile/lookup/name/" + USERNAME_PLACEHOLDER
                + ",profiles=https://sessionserver.mojang.com/session/minecraft/profile/" + UUID_PLACEHOLDER
                + ",joinserver=https://session.minecraft.net/game/joinserver.jsp"
                + ",checkserver=https://session.minecraft.net/game/checkserver.jsp");
        SERVICES.put("elyby", "textures=https://skinsystem.ely.by/textures/" + USERNAME_PLACEHOLDER
                + ",joinserver=https://account.ely.by/api/minecraft/session/legacy/join"
                + ",checkserver=https://account.ely.by/api/minecraft/session/legacy/hasJoined");
    }

    private TexturesSource textures;
    private String joinServer;
    private String checkServer;
    private String minecraftVersion;
    private String launcher;

    private Config() {}

    /**
     * Parses the options: takes the preset of <code>services</code>, puts the other options over it,
     * then checks the result.
     *
     * @param args the Java agent argument, may be <code>null</code>
     * @throws IllegalArgumentException if any of the options is invalid
     */
    static Config parse(String args) {
        Map<String, String> options = pairs(args);
        String services = options.containsKey("services") ? options.remove("services") : DEFAULT_SERVICES;
        String preset = SERVICES.get(services);
        if (preset == null) {
            throw new IllegalArgumentException("unknown services \"" + services + "\"");
        }

        Map<String, String> values = pairs(preset);
        // By default, we load the preset for Mojang. But the user might want to define/override some of the requests.
        // In such a case it's easy to break an invariant. So if we detect a parameter that doesn't match the scheme
        // used by the preset, we throw away all the conflicting parameters from the preset and trust the user's will
        Scheme chosen = Scheme.find(options.keySet());
        if (chosen != null) {
            for (Scheme scheme : Scheme.values()) {
                if (scheme != chosen) {
                    values.keySet().removeAll(scheme.keys);
                }
            }
        }

        values.putAll(options);

        Config config = new Config();
        config.textures = Scheme.of(values.keySet()).create(values);
        config.joinServer = shouldGetUrlAndRemoveFromMap(values, "joinserver");
        config.checkServer = shouldGetUrlAndRemoveFromMap(values, "checkserver");
        config.minecraftVersion = getAndRemoveFromMap(values, "minecraftVersion");
        config.launcher = getAndRemoveFromMap(values, "launcher");
        if (!values.isEmpty()) {
            throw new IllegalArgumentException("unknown key \"" + values.keySet().iterator().next() + "\"");
        }

        return config;
    }

    TexturesSource getTextures() {
        return textures;
    }

    String getJoinServer() {
        return joinServer;
    }

    String getCheckServer() {
        return checkServer;
    }

    /**
     * @return might be empty, but never null
     */
    String getMinecraftVersion() {
        return minecraftVersion;
    }

    /**
     * @return might be empty, but never null
     */
    String getLauncher() {
        return launcher;
    }

    @Override
    public String toString() {
        return textures + ", joinserver=" + joinServer + ", checkserver=" + checkServer + ", minecraftVersion=" + minecraftVersion
                + ", launcher=" + launcher;
    }

    /**
     * Splits "key1=value,key2=value2" string into the map.
     * Splits key from value on the first "=", so query parameters "?username={username}" aren't broken.
     */
    private static Map<String, String> pairs(String args) {
        // Use linked map to keep the order of parameters appearance
        Map<String, String> pairs = new LinkedHashMap<>();
        if (args == null || args.trim().isEmpty()) {
            return pairs;
        }

        for (String pair : args.split(",")) {
            int separator = pair.indexOf('=');
            if (separator == -1) {
                throw new IllegalArgumentException("expected key=value, got \"" + pair + "\"");
            }

            String key = pair.substring(0, separator).trim();
            if (pairs.put(key, pair.substring(separator + 1).trim()) != null) {
                throw new IllegalArgumentException("duplicate key \"" + key + "\"");
            }
        }

        return pairs;
    }

    private static String ensureTemplateAndRemoveFromMap(Map<String, String> values, String key, String placeholder) {
        String value = shouldGetAndRemoveFromMap(values, key);
        if (!value.contains(placeholder)) {
            throw new IllegalArgumentException("\"" + key + "\" must contain " + placeholder);
        }

        checkUrl(key, value.replace(placeholder, "placeholder"));
        return value;
    }

    private static String shouldGetUrlAndRemoveFromMap(Map<String, String> values, String key) {
        String value = shouldGetAndRemoveFromMap(values, key);
        checkUrl(key, value);

        return value;
    }

    private static String shouldGetAndRemoveFromMap(Map<String, String> values, String key) {
        String value = getAndRemoveFromMap(values, key);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("\"" + key + "\" must not be empty");
        }

        return value;
    }

    private static String getAndRemoveFromMap(Map<String, String> values, String key) {
        String value = values.remove(key);
        return value == null ? "" : value;
    }

    private static void checkUrl(String key, String value) {
        URL url;
        try {
            url = new URL(value);
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("\"" + key + "\" is not a valid URL: " + e.getMessage());
        }

        String protocol = url.getProtocol();
        if (!protocol.equals("http") && !protocol.equals("https")) {
            throw new IllegalArgumentException("\"" + key + "\" must be an http or https URL");
        }
    }

    private enum Scheme {
        PROFILES("uuids", "profiles") {
            @Override
            TexturesSource create(Map<String, String> values) {
                return new ProfilesSource(
                    ensureTemplateAndRemoveFromMap(values, "uuids", USERNAME_PLACEHOLDER),
                    ensureTemplateAndRemoveFromMap(values, "profiles", UUID_PLACEHOLDER)
                );
            }
        },
        TEXTURES("textures") {
            @Override
            TexturesSource create(Map<String, String> values) {
                return new TexturesJsonSource(
                    ensureTemplateAndRemoveFromMap(values, "textures", USERNAME_PLACEHOLDER)
                );
            }
        },
        SKIN_AND_CAPE("skins", "capes") {
            @Override
            TexturesSource create(Map<String, String> values) {
                return new SkinAndCapeSource(
                    ensureTemplateAndRemoveFromMap(values, "skins", USERNAME_PLACEHOLDER),
                    ensureTemplateAndRemoveFromMap(values, "capes", USERNAME_PLACEHOLDER)
                );
            }
        };

        private final List<String> keys;

        Scheme(String... keys) {
            this.keys = Arrays.asList(keys);
        }

        abstract TexturesSource create(Map<String, String> values);

        /**
         * @return the only scheme any of the keys belongs to, <code>null</code> if none
         */
        static Scheme find(Set<String> keys) {
            Scheme found = null;
            for (Scheme scheme : values()) {
                if (Collections.disjoint(scheme.keys, keys)) {
                    continue;
                }

                if (found != null) {
                    throw new IllegalArgumentException(found.keys + " and " + scheme.keys + " can't be combined");
                }

                found = scheme;
            }

            return found;
        }

        static Scheme of(Set<String> keys) {
            // never null: every preset brings a scheme
            Scheme scheme = find(keys);
            if (!keys.containsAll(scheme.keys)) {
                throw new IllegalArgumentException(scheme.keys + " must be set together");
            }

            return scheme;
        }
    }
}
