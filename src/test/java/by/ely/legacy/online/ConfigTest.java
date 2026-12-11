package by.ely.legacy.online;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * AI generated.
 */
class ConfigTest {
    private static final String MOJANG_TEXTURES = "uuids=https://api.minecraftservices.com/minecraft/profile/lookup/name/{username}, "
            + "profiles=https://sessionserver.mojang.com/session/minecraft/profile/{uuid}";
    private static final String MOJANG_JOIN = "https://session.minecraft.net/game/joinserver.jsp";
    private static final String MOJANG_CHECK = "https://session.minecraft.net/game/checkserver.jsp";
    private static final String ELY_TEXTURES = "textures=https://skinsystem.ely.by/textures/{username}";
    private static final String ELY_JOIN = "https://account.ely.by/api/minecraft/session/legacy/join";
    private static final String ELY_CHECK = "https://account.ely.by/api/minecraft/session/legacy/hasJoined";

    @Test
    void defaultsToMojang() {
        for (String args : new String[] {null, "", "  ", "services=mojang"}) {
            Config config = Config.parse(args);
            assertEquals(MOJANG_TEXTURES, config.getTextures().toString());
            assertEquals(MOJANG_JOIN, config.getJoinServer());
            assertEquals(MOJANG_CHECK, config.getCheckServer());
            assertEquals("", config.getMinecraftVersion());
            assertEquals("", config.getLauncher());
        }
    }

    @Test
    void presetsEly() {
        Config config = Config.parse("services=elyby");
        assertEquals(ELY_TEXTURES, config.getTextures().toString());
        assertEquals(ELY_JOIN, config.getJoinServer());
        assertEquals(ELY_CHECK, config.getCheckServer());
    }

    @Test
    void overridesSinglePresetValues() {
        // the order of the keys doesn't matter
        for (String args : new String[] {"services=mojang,uuids=https://example.com/{username}", "uuids=https://example.com/{username},services=mojang"}) {
            Config config = Config.parse(args);
            assertEquals("uuids=https://example.com/{username}, profiles=https://sessionserver.mojang.com/session/minecraft/profile/{uuid}",
                    config.getTextures().toString());
            assertEquals(MOJANG_JOIN, config.getJoinServer());
        }
    }

    @Test
    void anotherSchemeReplacesPresetOne() {
        Config config = Config.parse("textures=https://skinsystem.ely.by/textures/{username}");
        assertEquals(ELY_TEXTURES, config.getTextures().toString());
        assertEquals(MOJANG_JOIN, config.getJoinServer());

        config = Config.parse(" services = elyby , skins = https://example.com/s/{username}.png?a=1 ,capes=http://example.com/c/{username}.png,"
                + "joinserver=https://example.com/join,checkserver=http://example.com/check,minecraftVersion=1.5.2,launcher=My Launcher/1.0");
        assertEquals("skins=https://example.com/s/{username}.png?a=1, capes=http://example.com/c/{username}.png", config.getTextures().toString());
        assertEquals("https://example.com/join", config.getJoinServer());
        assertEquals("http://example.com/check", config.getCheckServer());
        assertEquals("1.5.2", config.getMinecraftVersion());
        assertEquals("My Launcher/1.0", config.getLauncher());
    }

    @Test
    void checksSchemeInvariants() {
        assertEquals("[uuids, profiles] must be set together", message("services=elyby,uuids=https://example.com/{username}"));
        assertEquals("[skins, capes] must be set together", message("skins=https://example.com/{username}.png"));
        assertEquals("[textures] and [skins, capes] can't be combined",
                message("textures=https://example.com/{username},skins=https://example.com/{username}.png"));
    }

    @Test
    void rejectsInvalidOptions() {
        String[] invalid = {
                "joins=https://example.com/join",
                "skins",
                "launcher=a,,minecraftVersion=1",
                "launcher=a,launcher=b",
                "services=foo",
                "services=",
                "joinserver=",
                "uuids=",
                "joinserver=example.com/join",
                "joinserver=ftp://example.com/join",
                "profiles=https://example.com/{username}",
                "skins=https://example.com/skin.png,capes=https://example.com/{username}.png",
        };

        for (final String args : invalid) {
            assertThrows(IllegalArgumentException.class, () -> Config.parse(args), args);
        }
    }

    private static String message(String args) {
        return assertThrows(IllegalArgumentException.class, () -> Config.parse(args), args).getMessage();
    }
}
