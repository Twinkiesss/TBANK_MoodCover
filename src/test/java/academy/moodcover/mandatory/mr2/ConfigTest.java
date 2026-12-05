package academy.moodcover.mandatory.mr2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.moodcover.ConfigLoader;
import academy.moodcover.RenderConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("MR2. Конфигурация")
class ConfigTest {

    @TempDir
    Path tempDir;

    @ParameterizedTest
    @ValueSource(strings = {"--width", "--height", "--iterations", "--threads"})
    @DisplayName("Значение <= 0 для \"{0}\" отклоняется")
    void nonPositiveNumbersAreRejected(String option) {
        assertThrows(IllegalArgumentException.class, () -> ConfigLoader.load(new String[] {option, "0"}));
    }

    @Test
    @DisplayName("Пустой список трансформаций отклоняется")
    void emptyFunctionListIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ConfigLoader.load(new String[] {"--functions", ""}));
    }

    @Test
    @DisplayName("Неизвестная трансформация отклоняется с понятным сообщением")
    void unknownFunctionIsRejected() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> ConfigLoader.load(new String[] {"--functions", "spiral:1.0"}));

        assertTrue(exception.getMessage().contains("Unknown transformation: spiral"));
    }

    @Test
    @DisplayName("Файл вывода без расширения .png отклоняется")
    void outputWithoutPngExtensionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ConfigLoader.load(new String[] {"--output", "result.jpg"}));
    }

    @Test
    @DisplayName("Параметры читаются из JSON-конфига")
    void parametersAreReadFromJson() throws IOException {
        Path configFile = tempDir.resolve("config.json");

        Files.writeString(configFile, """
                {
                  "width": 800,
                  "height": 600,
                  "iterations": 3000,
                  "seed": 17,
                  "threads": 2,
                  "output": "custom.png",
                  "preset": "chill",
                  "palette": "warm",
                  "functions": [
                    {"name": "swirl", "weight": 1.0}
                  ]
                }
                """);

        RenderConfig config = ConfigLoader.load(new String[] {"--config", configFile.toString()});

        assertEquals(800, config.width());
        assertEquals(600, config.height());
        assertEquals(3000, config.iterationCount());
        assertEquals(17L, config.seed());
        assertEquals(2, config.threads());
        assertEquals("custom.png", config.output());
        assertEquals(1, config.functions().size());
    }

    @Test
    @DisplayName("Невалидный JSON отклоняется")
    void invalidJsonIsRejected() throws IOException {
        Path configFile = tempDir.resolve("invalid.json");
        Files.writeString(configFile, "{ invalid json }");

        assertThrows(
                IllegalArgumentException.class,
                () -> ConfigLoader.load(new String[] {"--config", configFile.toString()}));
    }

    @Test
    @DisplayName("Пропущенные в конфиге поля заполняются значениями по умолчанию")
    void defaultsFillTheGaps() throws IOException {
        Path configFile = tempDir.resolve("partial.json");
        Files.writeString(configFile, """
                {
                  "width": 800
                }
                """);

        RenderConfig config = ConfigLoader.load(new String[] {"--config", configFile.toString()});

        assertEquals(800, config.width());
        assertEquals(1080, config.height());
        assertEquals(2500, config.iterationCount());
        assertEquals(5L, config.seed());
        assertEquals(1, config.threads());
        assertEquals("result.png", config.output());
    }

    @Test
    @DisplayName("CLI важнее конфига: JSON threads=2 плюс --threads 4 дают 4")
    void cliOverridesJson() throws IOException {
        Path configFile = tempDir.resolve("config.json");

        Files.writeString(configFile, """
                {
                  "threads": 2
                }
                """);

        RenderConfig config = ConfigLoader.load(new String[] {"--config", configFile.toString(), "--threads", "4"});

        assertEquals(4, config.threads());
    }
}
