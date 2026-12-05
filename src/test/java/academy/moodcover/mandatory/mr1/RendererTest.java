package academy.moodcover.mandatory.mr1;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.moodcover.AffineTransform;
import academy.moodcover.FlameFunction;
import academy.moodcover.Point;
import academy.moodcover.RenderConfig;
import academy.moodcover.Renderer;
import academy.moodcover.Variation;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("MR1. Рендерер")
class RendererTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Аффинное преобразование считается по формуле на известных числах")
    void affineTransformMatchesFormula() {
        AffineTransform transform = new AffineTransform(2, 3, 4, 5, 6, 7);

        Point result = transform.apply(new Point(1, 2));

        assertEquals(12, result.x(), 0.000001);
        assertEquals(24, result.y(), 0.000001);
    }

    @Test
    @DisplayName("Каждая нелинейная трансформация даёт посчитанный вручную результат")
    void everyVariationMatchesExpectedPoint() {
        Point input = new Point(2, 1);

        Point linear = Variation.LINEAR.apply(input);
        assertEquals(2, linear.x(), 0.000001);
        assertEquals(1, linear.y(), 0.000001);

        Point sinusoidal = Variation.SINUSOIDAL.apply(input);
        assertEquals(Math.sin(2), sinusoidal.x(), 0.000001);
        assertEquals(Math.sin(1), sinusoidal.y(), 0.000001);

        Point spherical = Variation.SPHERICAL.apply(input);
        assertEquals(0.4, spherical.x(), 0.000001);
        assertEquals(0.2, spherical.y(), 0.000001);

        Point swirl = Variation.SWIRL.apply(new Point(1, 0));
        assertEquals(Math.sin(1), swirl.x(), 0.000001);
        assertEquals(Math.cos(1), swirl.y(), 0.000001);
    }

    @Test
    @DisplayName("PNG создаётся, не пуст и совпадает по размеру с конфигом")
    void pngIsCreatedWithConfiguredSize() throws Exception {
        RenderConfig config = createConfig(42, 100_000);

        BufferedImage image = Renderer.render(config, new Random(config.seed()));

        Path output = tempDir.resolve("test.png");

        Renderer.savePng(image, output);

        assertTrue(java.nio.file.Files.exists(output));
        assertTrue(java.nio.file.Files.size(output) > 0);

        BufferedImage loaded = ImageIO.read(output.toFile());

        assertEquals(config.width(), loaded.getWidth());
        assertEquals(config.height(), loaded.getHeight());

        assertTrue(hasColoredPixels(loaded));
    }

    @Test
    @DisplayName("Одинаковый конфиг, seed и число потоков дают одинаковый результат")
    void sameInputsProduceSameImage() {
        RenderConfig config = createConfig(42, 100_000);

        BufferedImage first = Renderer.render(config, new Random(config.seed()));

        BufferedImage second = Renderer.render(config, new Random(config.seed()));

        assertArrayEquals(
                first.getRGB(0, 0, config.width(), config.height(), null, 0, config.width()),
                second.getRGB(0, 0, config.width(), config.height(), null, 0, config.width()));
    }

    @Test
    @DisplayName("Разный seed даёт разный результат")
    void differentSeedProducesDifferentImage() {
        RenderConfig firstConfig = createConfig(42, 100_000);
        RenderConfig secondConfig = createConfig(123, 100_000);

        BufferedImage first = Renderer.render(firstConfig, new Random(firstConfig.seed()));

        BufferedImage second = Renderer.render(secondConfig, new Random(secondConfig.seed()));

        int[] firstPixels = first.getRGB(0, 0, firstConfig.width(), firstConfig.height(), null, 0, firstConfig.width());

        int[] secondPixels =
                second.getRGB(0, 0, secondConfig.width(), secondConfig.height(), null, 0, secondConfig.width());

        assertNotEquals(java.util.Arrays.hashCode(firstPixels), java.util.Arrays.hashCode(secondPixels));
    }

    private RenderConfig createConfig(long seed, int iterations) {
        List<FlameFunction> functions = List.of(
                new FlameFunction(new AffineTransform(0.75, 0, -0.15, 0, 0.75, 0), Variation.LINEAR, 1.0, 0xFF7043),
                new FlameFunction(
                        new AffineTransform(0.65, 0.12, 0.2, -0.12, 0.65, 0.1), Variation.SINUSOIDAL, 1.0, 0xFFCA80),
                new FlameFunction(new AffineTransform(0.7, 0, 0.1, 0, 0.7, -0.1), Variation.SPHERICAL, 1.0, 0x80DEEA),
                new FlameFunction(new AffineTransform(0.6, 0.15, -0.1, -0.15, 0.6, 0), Variation.SWIRL, 1.0, 0xCE93D8));

        return new RenderConfig(128, 128, iterations, seed, "test.png", functions);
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
