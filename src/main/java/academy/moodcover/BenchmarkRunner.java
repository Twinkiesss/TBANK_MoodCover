package academy.moodcover;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public final class BenchmarkRunner {

    private static final int[] DEFAULT_THREAD_COUNTS = {1, 2, 4, 8};
    private static final int NANOSECONDS_PER_MILLISECOND = 1_000_000;
    private static final int DECIMAL_PLACES = 2;
    private static final int PNG_EXTENSION_LENGTH = 4;

    private BenchmarkRunner() {}

    public static int[] defaultThreadCounts() {
        return Arrays.copyOf(DEFAULT_THREAD_COUNTS, DEFAULT_THREAD_COUNTS.length);
    }

    public static String run(RenderConfig baseConfig, int[] threadCounts, Path reportPath) throws IOException {

        if (baseConfig == null || threadCounts == null || reportPath == null) {
            throw new IllegalArgumentException("Benchmark arguments must not be null");
        }

        int[] counts = Arrays.stream(threadCounts).distinct().sorted().toArray();

        if (counts.length == 0 || counts[0] != 1) {
            throw new IllegalArgumentException("Benchmark thread counts must include 1");
        }

        for (int count : counts) {
            if (count <= 0) {
                throw new IllegalArgumentException("Thread count must be positive");
            }
        }

        long[] times = new long[counts.length];
        Path[] imagePaths = new Path[counts.length];

        for (int index = 0; index < counts.length; index++) {
            int threads = counts[index];
            RenderConfig config = copyWithThreads(baseConfig, threads);

            long start = System.nanoTime();
            BufferedImage image = Renderer.render(config, new Random(config.seed()));
            long elapsed = System.nanoTime() - start;

            times[index] = elapsed;

            Path outputPath = imagePath(baseConfig.output(), threads);
            ImageBuilder.savePng(image, outputPath);
            imagePaths[index] = outputPath;
        }

        String report = createReport(baseConfig, counts, times, imagePaths);

        Path parent = reportPath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Files.writeString(reportPath, report);
        return report;
    }

    public static String createReport(RenderConfig config, int[] threadCounts, long[] timesNanos, Path[] imagePaths) {

        if (threadCounts.length != timesNanos.length
                || threadCounts.length != imagePaths.length
                || threadCounts.length == 0) {
            throw new IllegalArgumentException("Benchmark result arrays must have equal non-zero lengths");
        }

        long baseline = -1;
        for (int index = 0; index < threadCounts.length; index++) {
            if (threadCounts[index] == 1) {
                baseline = timesNanos[index];
                break;
            }
        }

        if (baseline <= 0) {
            throw new IllegalArgumentException("Benchmark results must contain a positive one-thread time");
        }

        StringBuilder report = new StringBuilder();

        report.append("# MoodCover benchmark\n\n");
        report.append("## Configuration\n\n");
        report.append("- Resolution: ")
                .append(config.width())
                .append("x")
                .append(config.height())
                .append('\n');
        report.append("- Iterations: ").append(config.iterationCount()).append('\n');
        report.append("- Seed: ").append(config.seed()).append('\n');
        report.append("- Preset: ").append(config.preset()).append('\n');
        report.append("- Palette: ").append(config.palette()).append("\n\n");

        report.append("| Threads | Time ms | Speedup | PNG |\n");
        report.append("|---:|---:|---:|---|\n");

        for (int index = 0; index < threadCounts.length; index++) {
            double timeMs = timesNanos[index] / (double) NANOSECONDS_PER_MILLISECOND;
            double speedup = baseline / (double) timesNanos[index];

            report.append("| ")
                    .append(threadCounts[index])
                    .append(" | ")
                    .append(String.format(Locale.ROOT, "%." + DECIMAL_PLACES + "f", timeMs))
                    .append(" | ")
                    .append(String.format(Locale.ROOT, "%." + DECIMAL_PLACES + "f", speedup))
                    .append(" | ")
                    .append(imagePaths[index])
                    .append(" |\n");
        }

        return report.toString();
    }

    private static RenderConfig copyWithThreads(RenderConfig config, int threads) {
        return new RenderConfig(
                config.width(),
                config.height(),
                config.iterationCount(),
                config.seed(),
                config.output(),
                config.functions(),
                threads,
                config.preset(),
                config.palette());
    }

    private static Path imagePath(String output, int threads) {
        Path original = Path.of(output);
        String filename = original.getFileName().toString();
        String stem = filename.substring(0, filename.length() - PNG_EXTENSION_LENGTH);

        return original.resolveSibling(stem + "-threads-" + threads + ".png");
    }
}
