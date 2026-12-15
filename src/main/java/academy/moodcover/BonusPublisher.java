package academy.moodcover;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

public final class BonusPublisher {

    private BonusPublisher() {}

    public static Path publish(Path image, RenderConfig config, Path outputDirectory, int symmetryLevel)
            throws IOException {

        Objects.requireNonNull(image, "Image path must not be null");
        Objects.requireNonNull(config, "Config must not be null");
        Objects.requireNonNull(outputDirectory, "Output directory must not be null");

        if (!Files.isRegularFile(image)) {
            throw new IllegalArgumentException("Image does not exist: " + image);
        }

        Files.createDirectories(outputDirectory);

        Path publishedImage = outputDirectory.resolve("cover.png");
        Files.copy(image, publishedImage, StandardCopyOption.REPLACE_EXISTING);

        String html = createHtml(config, symmetryLevel);
        Path index = outputDirectory.resolve("index.html");

        Files.writeString(index, html);
        return index;
    }

    private static String createHtml(RenderConfig config, int symmetryLevel) {
        return createHtmlHeader() + createHtmlImage() + createHtmlParameters(config, symmetryLevel) + """
                </body>
                </html>
                """;
    }

    private static String createHtmlHeader() {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <title>MoodCover publication</title>
                    <style>
                        body {
                            font-family: Arial, sans-serif;
                            max-width: 900px;
                            margin: 40px auto;
                            padding: 0 20px;
                            background: #171923;
                            color: #f7fafc;
                        }
                        img {
                            display: block;
                            width: 100%%;
                            height: auto;
                            border-radius: 12px;
                        }
                        .parameters {
                            background: #252a3a;
                            padding: 20px;
                            border-radius: 12px;
                            margin-top: 20px;
                        }
                        li {
                            margin: 10px 0;
                        }
                    </style>
                </head>
                <body>
                """;
    }

    private static String createHtmlImage() {
        return """
                <h1>MoodCover</h1>
                <p>Generated fractal flame artwork</p>
                <img src="cover.png" alt="Generated MoodCover image">
                """;
    }

    private static String createHtmlParameters(RenderConfig config, int symmetryLevel) {
        return """
                <div class="parameters">
                    <h2>Generation parameters</h2>
                    <ul>
                        <li>Resolution: %dx%d</li>
                        <li>Iterations: %d</li>
                        <li>Seed: %d</li>
                        <li>Threads: %d</li>
                        <li>Preset: %s</li>
                        <li>Palette: %s</li>
                        <li>Symmetry level: %d</li>
                    </ul>
                </div>
                """.formatted(
                        config.width(),
                        config.height(),
                        config.iterationCount(),
                        config.seed(),
                        config.threads(),
                        escapeHtml(config.preset()),
                        escapeHtml(config.palette()),
                        symmetryLevel);
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
