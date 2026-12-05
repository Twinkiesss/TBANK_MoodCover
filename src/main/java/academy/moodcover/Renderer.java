package academy.moodcover;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import javax.imageio.ImageIO;

public final class Renderer {

    private static final int BURN_IN = 20;
    private static final double GAMMA = 0.5;
    private static final double WORLD_MIN = -2.0;
    private static final double WORLD_MAX = 2.0;

    private static final double INITIAL_COORDINATE_OFFSET = 0.5;

    private static final int RED_SHIFT = 16;
    private static final int GREEN_SHIFT = 8;
    private static final int COLOR_MASK = 0xFF;
    private static final int MAX_COLOR_VALUE = 255;

    private Renderer() {}

    public static BufferedImage render(RenderConfig config, Random random) {
        Objects.requireNonNull(config, "Config must not be null");
        Objects.requireNonNull(random, "Random must not be null");

        int width = config.width();
        int height = config.height();

        int pixelCount = Math.multiplyExact(width, height);

        long[] hits = new long[pixelCount];
        long[] red = new long[pixelCount];
        long[] green = new long[pixelCount];
        long[] blue = new long[pixelCount];

        List<FlameFunction> functions = config.functions();

        double totalWeight =
                functions.stream().mapToDouble(FlameFunction::weight).sum();

        Point point = new Point(
                random.nextDouble() - INITIAL_COORDINATE_OFFSET, random.nextDouble() - INITIAL_COORDINATE_OFFSET);

        for (int i = 0; i < config.iterationCount(); i++) {
            FlameFunction function = chooseFunction(functions, totalWeight, random);

            point = function.apply(point);

            if (!Double.isFinite(point.x()) || !Double.isFinite(point.y())) {
                point = new Point(
                        random.nextDouble() - INITIAL_COORDINATE_OFFSET,
                        random.nextDouble() - INITIAL_COORDINATE_OFFSET);
                continue;
            }

            if (i < BURN_IN) {
                continue;
            }

            int pixelX = toPixel(point.x(), width);
            int pixelY = toPixel(point.y(), height);

            if (pixelX < 0 || pixelY < 0 || pixelX >= width || pixelY >= height) {
                continue;
            }

            int index = pixelY * width + pixelX;
            int color = function.color();

            hits[index]++;
            red[index] += (color >> RED_SHIFT) & COLOR_MASK;
            green[index] += (color >> GREEN_SHIFT) & COLOR_MASK;
            blue[index] += color & COLOR_MASK;
        }

        return createImage(width, height, hits, red, green, blue);
    }

    private static FlameFunction chooseFunction(List<FlameFunction> functions, double totalWeight, Random random) {
        double value = random.nextDouble() * totalWeight;
        double accumulated = 0;

        for (FlameFunction function : functions) {
            accumulated += function.weight();

            if (value < accumulated) {
                return function;
            }
        }

        return functions.get(functions.size() - 1);
    }

    private static int toPixel(double coordinate, int size) {
        if (coordinate < WORLD_MIN || coordinate > WORLD_MAX) {
            return -1;
        }

        return (int) ((coordinate - WORLD_MIN) / (WORLD_MAX - WORLD_MIN) * (size - 1));
    }

    private static BufferedImage createImage(
            int width, int height, long[] hits, long[] red, long[] green, long[] blue) {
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
