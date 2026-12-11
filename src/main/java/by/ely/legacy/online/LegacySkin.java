package by.ely.legacy.online;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * AI generated.
 */
final class LegacySkin {
    // the faces of the slim right arm as {x, y, width, height, classic x}; the outer side is the same in both models
    private static final int[][] SLIM_ARM = {
            {44, 16, 3, 4, 44},  // top
            {47, 16, 3, 4, 48},  // bottom
            {44, 20, 3, 12, 44}, // front
            {47, 20, 4, 12, 48}, // inner side
            {51, 20, 3, 12, 52}, // back
    };
    // a 3 px wide face becomes 4 px wide by doubling its middle column
    private static final int[] STRETCH = {0, 1, 1, 2};
    private static final int[] SHIFT = {0, 1, 2, 3};

    static byte[] convert(byte[] png, boolean slim) throws IOException {
        BufferedImage skin = ImageIO.read(new ByteArrayInputStream(png));
        if (skin == null) {
            throw new IOException("the skin isn't an image");
        }

        if (skin.getWidth() != 64 || skin.getHeight() != 32 && skin.getHeight() != 64) {
            throw new IOException("unsupported skin size " + skin.getWidth() + "x" + skin.getHeight());
        }

        // ARGB whatever ImageIO returned, e.g. an indexed image
        BufferedImage legacy = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = legacy.createGraphics();
        graphics.drawImage(skin, 0, 0, null);
        if (skin.getHeight() == 64) {
            // the old format has no second layer besides the hat, so the ones of the body and the right limbs go over
            // the first layer; the left limbs are mirrored from the right ones there
            graphics.drawImage(skin.getSubimage(0, 32, 56, 16), 0, 16, null);
        }

        graphics.dispose();
        // only the 64x64 format has the slim model
        if (slim && skin.getHeight() == 64) {
            widenArm(legacy);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(legacy, "png", out);

        return out.toByteArray();
    }

    private static void widenArm(BufferedImage skin) {
        int[] slim = skin.getRGB(0, 0, 64, 32, null, 0, 64);
        for (int[] face : SLIM_ARM) {
            int[] columns = face[2] == 3 ? STRETCH : SHIFT;
            for (int column = 0; column < 4; column++) {
                for (int y = face[1]; y < face[1] + face[3]; y++) {
                    skin.setRGB(face[4] + column, y, slim[y * 64 + face[0] + columns[column]]);
                }
            }
        }
    }
}
