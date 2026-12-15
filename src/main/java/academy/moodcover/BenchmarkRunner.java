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
        String htmlReport = createHtmlDocument(baseConfig, createHtmlRows(counts, times, imagePaths));

        Path parent = reportPath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Files.writeString(reportPath, report);

        Path htmlPath = htmlReportPath(reportPath);
        Files.writeString(htmlPath, htmlReport);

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

        appendMarkdownConfiguration(report, config);
        appendMarkdownResults(report, threadCounts, timesNanos, imagePaths, baseline);

        return report.toString();
    }

    private static void appendMarkdownConfiguration(StringBuilder report, RenderConfig config) {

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
    }

    private static void appendMarkdownResults(
            StringBuilder report, int[] threadCounts, long[] timesNanos, Path[] imagePaths, long baseline) {

        report.append("| Threads | Time ms | Speedup | PNG |\n");
        report.append("|---:|---:|---:|---|\n");

        for (int index = 0; index < threadCounts.length; index++) {
            double timeMs = timesNanos[index] / (double) NANOSECONDS_PER_MILLISECOND;
            double speedup = baseline / (double) timesNanos[index];

            report.append("| ")
                    .append(threadCounts[index])
                    .append(" | ")
                    .append(formatNumber(timeMs))
                    .append(" | ")
                    .append(formatNumber(speedup))
                    .append(" | ")
                    .append(imagePaths[index])
                    .append(" |\n");
        }
    }

    private static String createHtmlRows(int[] threadCounts, long[] timesNanos, Path[] imagePaths) {

        long baseline = findBaseline(threadCounts, timesNanos);
        StringBuilder rows = new StringBuilder();

        for (int index = 0; index < threadCounts.length; index++) {
            double timeMs = timesNanos[index] / (double) NANOSECONDS_PER_MILLISECOND;
            double speedup = baseline / (double) timesNanos[index];

            rows.append("<tr>")
                    .append("<td>")
                    .append(threadCounts[index])
                    .append("</td>")
                    .append("<td>")
                    .append(formatNumber(timeMs))
                    .append("</td>")
                    .append("<td>")
                    .append(formatNumber(speedup))
                    .append("</td>")
                    .append("<td>")
                    .append(escapeHtml(imagePaths[index].toString()))
                    .append("</td>")
                    .append("</tr>\n");
        }

        return rows.toString();
    }

    private static long findBaseline(int[] threadCounts, long[] timesNanos) {
        for (int index = 0; index < threadCounts.length; index++) {
            if (threadCounts[index] == 1 && timesNanos[index] > 0) {
                return timesNanos[index];
            }
        }

        throw new IllegalArgumentException("Benchmark results must contain a positive one-thread time");
    }

    private static String createHtmlDocument(RenderConfig config, String rows) {
        return createHtmlHead() + createHtmlConfiguration(config) + createHtmlResults(rows) + createHtmlFooter();
    }

    private static String createHtmlHead() {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <title>MoodCover benchmark</title>
                    <style>
                        body {
                            font-family: Arial, sans-serif;
                            max-width: 1000px;
                            margin: 40px auto;
                            padding: 0 20px;
                            background: #171923;
                            color: #f7fafc;
                        }
                        .panel {
                            background: #252a3a;
                            border-radius: 12px;
                            padding: 20px;
                            margin: 20px 0;
                        }
                        table {
                            width: 100%;
                            border-collapse: collapse;
                        }
                        th, td {
                            text-align: left;
                            padding: 12px;
                            border-bottom: 1px solid #454b60;
                        }
                        th {
                            color: #90cdf4;
                        }
                    </style>
                </head>
                <body>
                    <h1>MoodCover benchmark</h1>
                """;
    }

    private static String createHtmlConfiguration(RenderConfig config) {
        return """
                <div class="panel">
                    <h2>Configuration</h2>
                    <p>Resolution: %dx%d</p>
                    <p>Iterations: %d</p>
                    <p>Seed: %d</p>
                    <p>Preset: %s</p>
                    <p>Palette: %s</p>
                </div>
                """.formatted(
                        config.width(),
                        config.height(),
                        config.iterationCount(),
                        config.seed(),
                        escapeHtml(config.preset()),
                        escapeHtml(config.palette()));
    }

    private static String createHtmlResults(String rows) {
        return """
                <div class="panel">
                    <h2>Performance results</h2>
                    <table>
                        <thead>
                            <tr>
                                <th>Threads</th>
                                <th>Time (ms)</th>
                                <th>Speedup</th>
                                <th>PNG file</th>
                            </tr>
                        </thead>
                        <tbody>
                            %s
                        </tbody>
                    </table>
                </div>
                """.formatted(rows);
    }

    private static String createHtmlFooter() {
        return """
                </body>
                </html>
                """;
    }

    private static String formatNumber(double value) {
        return String.format(Locale.ROOT, "%." + DECIMAL_PLACES + "f", value);
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static Path htmlReportPath(Path reportPath) {
        String filename = reportPath.getFileName().toString();
        int extensionIndex = filename.lastIndexOf('.');

        String stem = extensionIndex > 0 ? filename.substring(0, extensionIndex) : filename;

        return reportPath.resolveSibling(stem + ".html");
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
