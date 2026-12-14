package academy.moodcover;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.IntConsumer;

public final class Renderer {

    private static final int BURN_IN = 20;
    private static final double WORLD_MIN = -2.0;
    private static final double WORLD_MAX = 2.0;
    private static final double INITIAL_COORDINATE_OFFSET = 0.5;

    private static final int RED_SHIFT = 16;
    private static final int GREEN_SHIFT = 8;
    private static final int COLOR_MASK = 0xFF;
    private static final int PROGRESS_STEPS = 10;
    private static final int PERCENTAGE_MULTIPLIER = 100;

    private Renderer() {}

    public static BufferedImage render(RenderConfig config, Random random) {
        return render(config, random, ignored -> {});
    }

    public static BufferedImage render(RenderConfig config, Random random, IntConsumer progressListener) {

        Objects.requireNonNull(config, "Config must not be null");
        Objects.requireNonNull(random, "Random must not be null");
        Objects.requireNonNull(progressListener, "Progress listener must not be null");

        int width = config.width();
        int height = config.height();
        int iterationCount = config.iterationCount();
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

        int progressInterval = Math.max(1, (iterationCount - 1) / PROGRESS_STEPS + 1);

        for (int i = 0; i < iterationCount; i++) {
            FlameFunction function = chooseFunction(functions, totalWeight, random);

            point = function.apply(point);

            if (!Double.isFinite(point.x()) || !Double.isFinite(point.y())) {
                point = new Point(
                        random.nextDouble() - INITIAL_COORDINATE_OFFSET,
                        random.nextDouble() - INITIAL_COORDINATE_OFFSET);
                reportProgress(i + 1, iterationCount, progressInterval, progressListener);
                continue;
            }

            if (i >= BURN_IN) {
                int pixelX = toPixel(point.x(), width);
                int pixelY = toPixel(point.y(), height);

                if (pixelX >= 0 && pixelY >= 0 && pixelX < width && pixelY < height) {

                    int index = pixelY * width + pixelX;
                    int color = function.color();

                    hits[index]++;
                    red[index] += (color >> RED_SHIFT) & COLOR_MASK;
                    green[index] += (color >> GREEN_SHIFT) & COLOR_MASK;
                    blue[index] += color & COLOR_MASK;
                }
            }

            reportProgress(i + 1, iterationCount, progressInterval, progressListener);
        }

        return ImageBuilder.build(width, height, hits, red, green, blue);
    }

    private static void reportProgress(int completed, int total, int interval, IntConsumer progressListener) {

        if (completed == total || completed % interval == 0) {
            int percentage = (int) ((long) completed * PERCENTAGE_MULTIPLIER / total);
            progressListener.accept(percentage);
        }
    }

    private static FlameFunction chooseFunction(List<FlameFunction> functions, double totalWeight, Random random) {

        double value = random.nextDouble() * totalWeight;
        double accumulated = 0.0;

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
}
