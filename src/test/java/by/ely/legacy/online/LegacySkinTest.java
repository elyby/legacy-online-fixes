package by.ely.legacy.online;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * AI generated.
 */
class LegacySkinTest {
    private static final int BASE = 0xff112233;
    private static final int OVERLAY = 0xff445566;

    @Test
    void flattensSecondLayer() throws IOException {
        BufferedImage skin = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        skin.setRGB(4, 20, BASE);     // right leg
        skin.setRGB(4, 36, OVERLAY);  // its second layer
        skin.setRGB(20, 20, BASE);    // body, its second layer is transparent
        skin.setRGB(40, 8, OVERLAY);  // hat

        BufferedImage legacy = convert(skin, false);
        assertEquals(64, legacy.getWidth());
        assertEquals(32, legacy.getHeight());
        assertEquals(OVERLAY, legacy.getRGB(4, 20));
        assertEquals(BASE, legacy.getRGB(20, 20));
        assertEquals(OVERLAY, legacy.getRGB(40, 8));
    }

    @Test
    void widensSlimArm() throws IOException {
        BufferedImage skin = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int x = 40; x < 56; x++) {
            // a distinct color for every column of the arm
            skin.setRGB(x, 16, 0xff000000 | x);
            skin.setRGB(x, 20, 0xff000000 | x << 8);
        }

        skin.setRGB(44, 36, OVERLAY);  // the second layer of the front, flattened before widening

        BufferedImage legacy = convert(skin, true);
        // top, bottom: 3 px faces get the middle column doubled
        assertColumns(legacy, 16, 0xff000000, 44, 44, 45, 45, 46);
        assertColumns(legacy, 16, 0xff000000, 48, 47, 48, 48, 49);
        // outer side as is, front with the overlay, inner side shifted, back
        assertColumns(legacy, 20, 0xff000000, 40, 40 << 8, 41 << 8, 42 << 8, 43 << 8);
        assertColumns(legacy, 20, 0, 44, OVERLAY, 0xff000000 | 45 << 8, 0xff000000 | 45 << 8, 0xff000000 | 46 << 8);
        assertColumns(legacy, 20, 0xff000000, 48, 47 << 8, 48 << 8, 49 << 8, 50 << 8);
        assertColumns(legacy, 20, 0xff000000, 52, 51 << 8, 52 << 8, 52 << 8, 53 << 8);
    }

    @Test
    void keepsLegacySkins() throws IOException {
        BufferedImage skin = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 64; x++) {
            skin.setRGB(x, x / 2, 0xff000000 | x);
        }

        // the 64x32 format has no slim model
        BufferedImage legacy = convert(skin, true);
        assertArrayEquals(skin.getRGB(0, 0, 64, 32, null, 0, 64), legacy.getRGB(0, 0, 64, 32, null, 0, 64));
    }

    @Test
    void rejectsOtherImages() {
        assertThrows(IOException.class, () -> LegacySkin.convert(png(new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB)), false));
        assertThrows(IOException.class, () -> LegacySkin.convert("not a png".getBytes("UTF-8"), false));
    }

    private static void assertColumns(BufferedImage image, int y, int base, int x, int... colors) {
        for (int i = 0; i < colors.length; i++) {
            assertEquals(Integer.toHexString(base | colors[i]), Integer.toHexString(image.getRGB(x + i, y)), "x=" + (x + i) + ", y=" + y);
        }
    }

    private static BufferedImage convert(BufferedImage skin, boolean slim) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(LegacySkin.convert(png(skin), slim)));
    }

    static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
