package academy.moodcover;

import java.awt.image.BufferedImage;
<<<<<<< HEAD
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
=======
import java.util.List;
import java.util.Objects;
import java.util.Random;
>>>>>>> feature/mr2-config-cli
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
<<<<<<< HEAD

    private static final int SEED_SHIFT_ONE = 30;
    private static final int SEED_SHIFT_TWO = 27;
    private static final int SEED_SHIFT_THREE = 31;
    private static final long SEED_INCREMENT = 0x9E3779B97F4A7C15L;
    private static final long SEED_MULTIPLIER_ONE = 0xBF58476D1CE4E5B9L;
    private static final long SEED_MULTIPLIER_TWO = 0x94D049BB133111EBL;
=======
>>>>>>> feature/mr2-config-cli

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
<<<<<<< HEAD
=======
        int iterationCount = config.iterationCount();
>>>>>>> feature/mr2-config-cli
        int pixelCount = Math.multiplyExact(width, height);
        int threadCount = Math.min(config.threads(), config.iterationCount());

        List<FlameFunction> functions = config.functions();
        double totalWeight =
                functions.stream().mapToDouble(FlameFunction::weight).sum();

        RenderContext context = new RenderContext(width, height, pixelCount, functions, totalWeight, progressListener);

        List<Buffers> results = renderInParallel(config.iterationCount(), threadCount, random.nextLong(), context);

        Buffers merged = new Buffers(pixelCount);
        for (Buffers result : results) {
            merged.merge(result);
        }

        return ImageBuilder.build(width, height, merged.hits, merged.red, merged.green, merged.blue);
    }

    private static List<Buffers> renderInParallel(
            int iterations, int threadCount, long baseSeed, RenderContext context) {

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        AtomicInteger completed = new AtomicInteger();
        ProgressTracker progress = new ProgressTracker(iterations, context.progressListener());

        try {
            List<Callable<Buffers>> tasks = new ArrayList<>();

            for (int threadIndex = 0; threadIndex < threadCount; threadIndex++) {
                int start = iterations * threadIndex / threadCount;
                int end = iterations * (threadIndex + 1) / threadCount;
                long threadSeed = mixSeed(baseSeed + SEED_INCREMENT * threadIndex);

                tasks.add(() -> {
                    Buffers buffers = new Buffers(context.pixelCount());
                    Random threadRandom = new Random(threadSeed);

                    renderRange(start, end, context, threadRandom, buffers);

                    progress.update(completed.addAndGet(end - start));
                    return buffers;
                });
            }

            List<Future<Buffers>> futures = executor.invokeAll(tasks);
            List<Buffers> results = new ArrayList<>();

            for (Future<Buffers> future : futures) {
                results.add(future.get());
            }

            progress.finish();
            return results;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Rendering was interrupted", exception);
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException("Rendering failed", cause);
        } finally {
            executor.shutdownNow();
        }
    }

    private static void renderRange(int start, int end, RenderContext context, Random random, Buffers buffers) {

        Point point = new Point(
                random.nextDouble() - INITIAL_COORDINATE_OFFSET, random.nextDouble() - INITIAL_COORDINATE_OFFSET);

<<<<<<< HEAD
        for (int iteration = start; iteration < end; iteration++) {
            FlameFunction function = chooseFunction(context.functions(), context.totalWeight(), random);
=======
        int progressInterval = Math.max(1, (iterationCount - 1) / PROGRESS_STEPS + 1);

        for (int i = 0; i < iterationCount; i++) {
            FlameFunction function = chooseFunction(functions, totalWeight, random);

>>>>>>> feature/mr2-config-cli
            point = function.apply(point);

            if (!Double.isFinite(point.x()) || !Double.isFinite(point.y())) {
                point = new Point(
                        random.nextDouble() - INITIAL_COORDINATE_OFFSET,
                        random.nextDouble() - INITIAL_COORDINATE_OFFSET);
                reportProgress(i + 1, iterationCount, progressInterval, progressListener);
                continue;
            }

<<<<<<< HEAD
            if (iteration < BURN_IN) {
                continue;
            }

            int pixelX = toPixel(point.x(), context.width());
            int pixelY = toPixel(point.y(), context.height());

            if (pixelX < 0 || pixelY < 0 || pixelX >= context.width() || pixelY >= context.height()) {
                continue;
            }

            int index = pixelY * context.width() + pixelX;
            int color = function.color();

            buffers.hits[index]++;
            buffers.red[index] += (color >> RED_SHIFT) & COLOR_MASK;
            buffers.green[index] += (color >> GREEN_SHIFT) & COLOR_MASK;
            buffers.blue[index] += color & COLOR_MASK;
        }
=======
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
>>>>>>> feature/mr2-config-cli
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
<<<<<<< HEAD

    private static long mixSeed(long value) {
        value = (value ^ (value >>> SEED_SHIFT_ONE)) * SEED_MULTIPLIER_ONE;
        value = (value ^ (value >>> SEED_SHIFT_TWO)) * SEED_MULTIPLIER_TWO;
        return value ^ (value >>> SEED_SHIFT_THREE);
    }

    private record RenderContext(
            int width,
            int height,
            int pixelCount,
            List<FlameFunction> functions,
            double totalWeight,
            IntConsumer progressListener) {}

    private static final class Buffers {

        private final long[] hits;
        private final long[] red;
        private final long[] green;
        private final long[] blue;

        private Buffers(int pixelCount) {
            hits = new long[pixelCount];
            red = new long[pixelCount];
            green = new long[pixelCount];
            blue = new long[pixelCount];
        }

        private void merge(Buffers other) {
            for (int index = 0; index < hits.length; index++) {
                hits[index] += other.hits[index];
                red[index] += other.red[index];
                green[index] += other.green[index];
                blue[index] += other.blue[index];
            }
        }
    }

    private static final class ProgressTracker {

        private final int total;
        private final IntConsumer listener;
        private int nextPercentage = PROGRESS_STEPS;

        private ProgressTracker(int total, IntConsumer listener) {
            this.total = total;
            this.listener = listener;
        }

        private synchronized void update(int completed) {
            int percentage = (int) ((long) completed * PERCENTAGE_MULTIPLIER / total);

            while (nextPercentage <= percentage && nextPercentage < PERCENTAGE_MULTIPLIER) {
                listener.accept(nextPercentage);
                nextPercentage += PROGRESS_STEPS;
            }
        }

        private synchronized void finish() {
            listener.accept(PERCENTAGE_MULTIPLIER);
        }
    }
=======
>>>>>>> feature/mr2-config-cli
}
