/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;
import javafx.geometry.Rectangle2D;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

final class AvatarPhotoTest {
    @Test void cropRetainsChosenRegionAndProducesBoundedSquare() throws Exception {
        var original = new BufferedImage(280, 160, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < original.getHeight(); y++) {
            for (int x = 0; x < original.getWidth(); x++) {
                original.setRGB(x, y, x < 140 ? 0xff2244fa : 0xfff74028);
            }
        }
        byte[] source = png(original);
        var blue = AvatarPhoto.crop(source, new Rectangle2D(0, 0, 130, 130));
        var red = AvatarPhoto.crop(source, new Rectangle2D(150, 0, 130, 130));
        assertNotEquals(blue, red);
        assertTrue(blue.bytes().length <= AvatarPhoto.MAX_BYTES);
        var result = ImageIO.read(new ByteArrayInputStream(blue.bytes()));
        assertEquals(result.getWidth(), result.getHeight());
        assertEquals(0xff2244fa, result.getRGB(10, 10));
        assertEquals(blue, AvatarPhoto.fromBytes(blue.bytes()));
    }

    @Test void detailedPhotoAndInvalidDimensionsStayWithinPreferenceBudget() throws Exception {
        var original = new BufferedImage(380, 380, BufferedImage.TYPE_INT_ARGB);
        var random = new Random(47);
        for (int y = 0; y < original.getHeight(); y++) {
            for (int x = 0; x < original.getWidth(); x++) {
                original.setRGB(x, y, 0xff000000 | random.nextInt(0x1000000));
            }
        }
        var normalized = AvatarPhoto.crop(png(original), new Rectangle2D(0, 0, 380, 380));
        assertTrue(normalized.bytes().length <= AvatarPhoto.MAX_BYTES);
        assertThrows(IOException.class, () -> AvatarPhoto.fromBytes(png(new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB))));
        assertThrows(IOException.class, () -> AvatarPhoto.fromBytes(new byte[AvatarPhoto.MAX_BYTES + 1]));
        assertThrows(IOException.class, () -> AvatarPhoto.fromBytes(new byte[] {1, 2, 3}));
    }

    static byte[] png(BufferedImage image) throws IOException {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(image, "PNG", bytes);
        return bytes.toByteArray();
    }
}
