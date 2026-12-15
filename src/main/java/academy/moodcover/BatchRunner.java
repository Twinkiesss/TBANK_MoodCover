package academy.moodcover;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class BatchRunner {

    private static final int FILE_NUMBER_WIDTH = 3;
    private static final int MIN_BATCH_COUNT = 1;
    private static final int MAX_BATCH_COUNT = 1000;

    private BatchRunner() {}

    public static List<Path> generate(RenderConfig baseConfig, int count, Path outputDirectory, int symmetryLevel)
            throws IOException {

        if (baseConfig == null || outputDirectory == null) {
            throw new IllegalArgumentException("Batch arguments must not be null");
        }

        if (count < MIN_BATCH_COUNT || count > MAX_BATCH_COUNT) {
            throw new IllegalArgumentException(
                    "Batch count must be between " + MIN_BATCH_COUNT + " and " + MAX_BATCH_COUNT);
        }

        Files.createDirectories(outputDirectory);

        List<Path> generatedFiles = new ArrayList<>();

        for (int index = 0; index < count; index++) {
            long seed = baseConfig.seed() + index;

            String filename = String.format("mood-cover-%0" + FILE_NUMBER_WIDTH + "d.png", index + 1);

            Path output = outputDirectory.resolve(filename);

            RenderConfig config = new RenderConfig(
                    baseConfig.width(),
                    baseConfig.height(),
                    baseConfig.iterationCount(),
                    seed,
                    output.toString(),
                    baseConfig.functions(),
                    baseConfig.threads(),
                    baseConfig.preset(),
                    baseConfig.palette());

            BufferedImage image = Renderer.render(config, new Random(seed), ignored -> {}, symmetryLevel);

            ImageBuilder.savePng(image, output);
            generatedFiles.add(output);

            System.out.println("Generated " + output + " (seed=" + seed + ")");
        }

        return List.copyOf(generatedFiles);
    }
}
