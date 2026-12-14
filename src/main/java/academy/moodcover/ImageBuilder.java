package academy.moodcover;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import javax.imageio.ImageIO;

public final class ImageBuilder {

    private static final double GAMMA = 0.5;

    private static final int RED_SHIFT = 16;
    private static final int GREEN_SHIFT = 8;
    private static final int MAX_COLOR_VALUE = 255;

    private ImageBuilder() {}

    public static BufferedImage build(int width, int height, long[] hits, long[] red, long[] green, long[] blue) {
        Objects.requireNonNull(hits, "Hits must not be null");
        Objects.requireNonNull(red, "Red channel must not be null");
        Objects.requireNonNull(green, "Green channel must not be null");
        Objects.requireNonNull(blue, "Blue channel must not be null");

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        long maxHits = 0;
        for (long hit : hits) {
            maxHits = Math.max(maxHits, hit);
        }

        if (maxHits == 0) {
            return image;
        }

        double logMax = Math.log1p((double) maxHits);

        for (int i = 0; i < hits.length; i++) {
            if (hits[i] == 0) {
                continue;
            }

            double brightness = Math.pow(Math.log1p((double) hits[i]) / logMax, GAMMA);

            int r = (int) Math.min(MAX_COLOR_VALUE, red[i] / (double) hits[i] * brightness);
            int g = (int) Math.min(MAX_COLOR_VALUE, green[i] / (double) hits[i] * brightness);
            int b = (int) Math.min(MAX_COLOR_VALUE, blue[i] / (double) hits[i] * brightness);

            int x = i % width;
            int y = i / width;

            image.setRGB(x, y, (r << RED_SHIFT) | (g << GREEN_SHIFT) | b);
        }

        return image;
    }

    public static void savePng(BufferedImage image, Path output) throws IOException {
        Objects.requireNonNull(image, "Image must not be null");
        Objects.requireNonNull(output, "Output must not be null");

        boolean written = ImageIO.write(image, "PNG", output.toFile());

        if (!written) {
            throw new IOException("PNG writer is not available");
        }
    }
}
