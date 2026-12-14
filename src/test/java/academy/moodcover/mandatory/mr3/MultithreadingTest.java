package academy.moodcover.mandatory.mr3;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.moodcover.AffineTransform;
import academy.moodcover.BenchmarkRunner;
import academy.moodcover.FlameFunction;
import academy.moodcover.RenderConfig;
import academy.moodcover.Renderer;
import academy.moodcover.Variation;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("MR3. Многопоточность и benchmark")
class MultithreadingTest {

    private static final int IMAGE_SIZE = 96;
    private static final int ITERATIONS = 50_000;
    private static final int BENCHMARK_ITERATIONS = 2_000;
    private static final long TEST_SEED = 42L;

    @TempDir
    Path tempDir;

    @ParameterizedTest
    @ValueSource(ints = {2, 4})
    @DisplayName("Рендер на {0} потоках завершается успешно и даёт непустое изображение")
    void multithreadedRenderProducesNonEmptyImage(int threads) {
        RenderConfig config = createConfig(threads, ITERATIONS);

        BufferedImage image = Renderer.render(config, new Random(config.seed()));

        assertTrue(hasColoredPixels(image));
    }

    @Test
    @DisplayName("Многопоточный рендер не приводит к исключениям конкурентного доступа")
    void noConcurrencyExceptions() {
        RenderConfig config = createConfig(4, ITERATIONS);

        assertDoesNotThrow(() -> Renderer.render(config, new Random(config.seed())));
    }

    @Test
    @DisplayName("Одинаковые конфиг, seed и число потоков дают одинаковый результат")
    void resultIsReproducibleForFixedThreadCount() {
        RenderConfig config = createConfig(4, ITERATIONS);

        BufferedImage first = Renderer.render(config, new Random(config.seed()));

        BufferedImage second = Renderer.render(config, new Random(config.seed()));

        assertTrue(Arrays.equals(pixels(first), pixels(second)));
    }

    @Test
    @DisplayName("Benchmark-отчёт содержит строки для 1, 2, 4 и 8 потоков со временем и speedup")
    void benchmarkReportHasAllThreadCounts() throws Exception {
        RenderConfig config = createConfig(1, BENCHMARK_ITERATIONS);
        Path reportPath = tempDir.resolve("benchmark.md");

        String report = BenchmarkRunner.run(config, new int[] {1, 2, 4, 8}, reportPath);

        assertTrue(Files.exists(reportPath));
        assertTrue(Files.size(reportPath) > 0);

        assertTrue(report.contains("| Threads | Time ms | Speedup | PNG |"));

        assertTrue(report.contains("| 1 |"));
        assertTrue(report.contains("| 2 |"));
        assertTrue(report.contains("| 4 |"));
        assertTrue(report.contains("| 8 |"));

        assertTrue(report.contains("Speedup"));
        assertFalse(report.isBlank());
    }

    private RenderConfig createConfig(int threads, int iterations) {
        List<FlameFunction> functions = List.of(
                new FlameFunction(new AffineTransform(0.75, 0, -0.15, 0, 0.75, 0), Variation.LINEAR, 1.0, 0xFF7043),
                new FlameFunction(
                        new AffineTransform(0.65, 0.12, 0.2, -0.12, 0.65, 0.1), Variation.SINUSOIDAL, 1.0, 0xFFCA80),
                new FlameFunction(new AffineTransform(0.7, 0, 0.1, 0, 0.7, -0.1), Variation.SPHERICAL, 1.0, 0x80DEEA),
                new FlameFunction(new AffineTransform(0.6, 0.15, -0.1, -0.15, 0.6, 0), Variation.SWIRL, 1.0, 0xCE93D8));

        return new RenderConfig(
                IMAGE_SIZE,
                IMAGE_SIZE,
                iterations,
                TEST_SEED,
                tempDir.resolve("test.png").toString(),
                functions,
                threads,
                "chill",
                "warm");
    }

    private int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    private boolean hasColoredPixels(BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) != 0xFF000000) {
                    return true;
                }
            }
        }

        return false;
    }
}
